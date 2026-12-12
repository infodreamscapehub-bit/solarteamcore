package ro.solarstudios.flowcity.egk.jobs.core.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import ro.solarstudios.flowcity.egk.core.db.DatabaseManager;
import ro.solarstudios.flowcity.egk.core.db.SQLDialectHelper;
import ro.solarstudios.flowcity.egk.jobs.EJobs;
import ro.solarstudios.flowcity.egk.jobs.core.database.CocaDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.database.CourierDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.database.ElectricianDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.database.FarmerDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.database.GunoierDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.database.HunterDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.database.MinerDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.database.PadurarDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.database.PescarDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.database.PizzaChefDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.database.SudorDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.database.TiristDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.model.Job;

public class JobDatabase {
    private static final Map<UUID, String> activeJobCache = new ConcurrentHashMap<UUID, String>();

    public static CompletableFuture<Void> init() {
        return DatabaseManager.queryAsync(conn -> {
            try (Statement stmt = conn.createStatement();){
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_farmer_progress (uuid VARCHAR(36) PRIMARY KEY,level INTEGER DEFAULT 1,xp INTEGER DEFAULT 0,unpaid_planted INTEGER DEFAULT 0,unpaid_fertilized INTEGER DEFAULT 0,unpaid_harvested INTEGER DEFAULT 0,unpaid_money DOUBLE DEFAULT 0.0,unpaid_xp INTEGER DEFAULT 0);");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_farmer_progress", "unpaid_money", "DOUBLE DEFAULT 0.0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_farmer_progress", "unpaid_xp", "INTEGER DEFAULT 0");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_farmer_lands (name VARCHAR(32) PRIMARY KEY,world VARCHAR(64) NOT NULL,x1 INTEGER NOT NULL,y1 INTEGER NOT NULL,z1 INTEGER NOT NULL,x2 INTEGER NOT NULL,y2 INTEGER NOT NULL,z2 INTEGER NOT NULL);");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_farmer_stations (name VARCHAR(64) PRIMARY KEY,type VARCHAR(16) NOT NULL,world VARCHAR(64) NOT NULL,x DOUBLE NOT NULL,y DOUBLE NOT NULL,z DOUBLE NOT NULL,yaw FLOAT NOT NULL);");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_farmer_safety_zones (name VARCHAR(32) PRIMARY KEY,world VARCHAR(64) NOT NULL,x1 INTEGER NOT NULL,y1 INTEGER NOT NULL,z1 INTEGER NOT NULL,x2 INTEGER NOT NULL,y2 INTEGER NOT NULL,z2 INTEGER NOT NULL);");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_courier_progress (uuid VARCHAR(36) PRIMARY KEY,level INTEGER DEFAULT 1,xp INTEGER DEFAULT 0,delivered_packages INTEGER DEFAULT 0,unpaid_money DOUBLE DEFAULT 0.0,unpaid_xp INTEGER DEFAULT 0,total_money DOUBLE DEFAULT 0.0,unpaid_delivered INTEGER DEFAULT 0);");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_courier_progress", "total_money", "DOUBLE DEFAULT 0.0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_courier_progress", "unpaid_delivered", "INTEGER DEFAULT 0");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_courier_destinations (name VARCHAR(64) PRIMARY KEY,world VARCHAR(64) NOT NULL,x DOUBLE NOT NULL,y DOUBLE NOT NULL,z DOUBLE NOT NULL,radius DOUBLE NOT NULL);");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_courier_chests (name VARCHAR(64) PRIMARY KEY,world VARCHAR(64) NOT NULL,x INTEGER NOT NULL,y INTEGER NOT NULL,z INTEGER NOT NULL);");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_courier_stations (name VARCHAR(64) PRIMARY KEY,type VARCHAR(16) NOT NULL,world VARCHAR(64) NOT NULL,x DOUBLE NOT NULL,y DOUBLE NOT NULL,z DOUBLE NOT NULL,yaw FLOAT NOT NULL);");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_tirist_progress (uuid VARCHAR(36) PRIMARY KEY,level INTEGER DEFAULT 1,xp INTEGER DEFAULT 0,delivered_containers INTEGER DEFAULT 0,unpaid_money DOUBLE DEFAULT 0.0,unpaid_xp INTEGER DEFAULT 0,total_money DOUBLE DEFAULT 0.0,unpaid_delivered INTEGER DEFAULT 0);");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_tirist_progress", "level", "INTEGER DEFAULT 1");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_tirist_progress", "xp", "INTEGER DEFAULT 0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_tirist_progress", "delivered_containers", "INTEGER DEFAULT 0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_tirist_progress", "unpaid_money", "DOUBLE DEFAULT 0.0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_tirist_progress", "unpaid_xp", "INTEGER DEFAULT 0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_tirist_progress", "total_money", "DOUBLE DEFAULT 0.0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_tirist_progress", "unpaid_delivered", "INTEGER DEFAULT 0");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_tirist_destinations (name VARCHAR(64) PRIMARY KEY,world VARCHAR(64) NOT NULL,x DOUBLE NOT NULL,y DOUBLE NOT NULL,z DOUBLE NOT NULL,radius DOUBLE NOT NULL);");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_tirist_stations (name VARCHAR(64) PRIMARY KEY,type VARCHAR(16) NOT NULL,world VARCHAR(64) NOT NULL,x DOUBLE NOT NULL,y DOUBLE NOT NULL,z DOUBLE NOT NULL,yaw FLOAT NOT NULL);");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_pizzachef_progress (uuid VARCHAR(36) PRIMARY KEY,level INTEGER DEFAULT 1,xp INTEGER DEFAULT 0,delivered_pizzas INTEGER DEFAULT 0,unpaid_money DOUBLE DEFAULT 0.0,unpaid_xp INTEGER DEFAULT 0,total_money DOUBLE DEFAULT 0.0,unpaid_delivered INTEGER DEFAULT 0,stock_dough INTEGER DEFAULT 10,stock_sauce INTEGER DEFAULT 10,stock_cheese INTEGER DEFAULT 10,stock_toppings INTEGER DEFAULT 10,upgrade_engine INTEGER DEFAULT 0,upgrade_thermal INTEGER DEFAULT 0,upgrade_neon INTEGER DEFAULT 0);");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_pizzachef_progress", "stock_dough", "INTEGER DEFAULT 10");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_pizzachef_progress", "stock_sauce", "INTEGER DEFAULT 10");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_pizzachef_progress", "stock_cheese", "INTEGER DEFAULT 10");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_pizzachef_progress", "stock_toppings", "INTEGER DEFAULT 10");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_pizzachef_progress", "upgrade_engine", "INTEGER DEFAULT 0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_pizzachef_progress", "upgrade_thermal", "INTEGER DEFAULT 0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_pizzachef_progress", "upgrade_neon", "INTEGER DEFAULT 0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_pizzachef_progress", "level", "INTEGER DEFAULT 1");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_pizzachef_progress", "xp", "INTEGER DEFAULT 0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_pizzachef_progress", "delivered_pizzas", "INTEGER DEFAULT 0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_pizzachef_progress", "unpaid_money", "DOUBLE DEFAULT 0.0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_pizzachef_progress", "unpaid_xp", "INTEGER DEFAULT 0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_pizzachef_progress", "total_money", "DOUBLE DEFAULT 0.0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_pizzachef_progress", "unpaid_delivered", "INTEGER DEFAULT 0");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_pizzachef_destinations (name VARCHAR(64) PRIMARY KEY,world VARCHAR(64) NOT NULL,x DOUBLE NOT NULL,y DOUBLE NOT NULL,z DOUBLE NOT NULL,radius DOUBLE NOT NULL);");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_pizzachef_stations (name VARCHAR(64) PRIMARY KEY,type VARCHAR(16) NOT NULL,world VARCHAR(64) NOT NULL,x DOUBLE NOT NULL,y DOUBLE NOT NULL,z DOUBLE NOT NULL,yaw FLOAT NOT NULL);");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_electrician_progress (uuid VARCHAR(36) PRIMARY KEY,level INTEGER DEFAULT 1,xp INTEGER DEFAULT 0,delivered_jobs INTEGER DEFAULT 0,unpaid_money DOUBLE DEFAULT 0.0,unpaid_xp INTEGER DEFAULT 0,total_money DOUBLE DEFAULT 0.0,unpaid_delivered INTEGER DEFAULT 0);");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_electrician_progress", "level", "INTEGER DEFAULT 1");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_electrician_progress", "xp", "INTEGER DEFAULT 0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_electrician_progress", "delivered_jobs", "INTEGER DEFAULT 0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_electrician_progress", "unpaid_money", "DOUBLE DEFAULT 0.0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_electrician_progress", "unpaid_xp", "INTEGER DEFAULT 0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_electrician_progress", "total_money", "DOUBLE DEFAULT 0.0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_electrician_progress", "unpaid_delivered", "INTEGER DEFAULT 0");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_electrician_destinations (name VARCHAR(64) PRIMARY KEY,world VARCHAR(64) NOT NULL,x DOUBLE NOT NULL,y DOUBLE NOT NULL,z DOUBLE NOT NULL,radius DOUBLE NOT NULL);");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_electrician_stations (name VARCHAR(64) PRIMARY KEY,type VARCHAR(16) NOT NULL,world VARCHAR(64) NOT NULL,x DOUBLE NOT NULL,y DOUBLE NOT NULL,z DOUBLE NOT NULL,yaw FLOAT NOT NULL);");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_gunoier_progress (uuid VARCHAR(36) PRIMARY KEY,level INTEGER DEFAULT 1,xp INTEGER DEFAULT 0,delivered_bags INTEGER DEFAULT 0,unpaid_money DOUBLE DEFAULT 0.0,unpaid_xp INTEGER DEFAULT 0,total_money DOUBLE DEFAULT 0.0,unpaid_delivered INTEGER DEFAULT 0,unpaid_night_delivered INTEGER DEFAULT 0);");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_gunoier_progress", "level", "INTEGER DEFAULT 1");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_gunoier_progress", "xp", "INTEGER DEFAULT 0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_gunoier_progress", "delivered_bags", "INTEGER DEFAULT 0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_gunoier_progress", "unpaid_money", "DOUBLE DEFAULT 0.0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_gunoier_progress", "unpaid_xp", "INTEGER DEFAULT 0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_gunoier_progress", "total_money", "DOUBLE DEFAULT 0.0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_gunoier_progress", "unpaid_delivered", "INTEGER DEFAULT 0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_gunoier_progress", "unpaid_night_delivered", "INTEGER DEFAULT 0");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_gunoier_destinations (name VARCHAR(64) PRIMARY KEY,world VARCHAR(64) NOT NULL,x DOUBLE NOT NULL,y DOUBLE NOT NULL,z DOUBLE NOT NULL,radius DOUBLE NOT NULL);");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_gunoier_stations (name VARCHAR(64) PRIMARY KEY,type VARCHAR(16) NOT NULL,world VARCHAR(64) NOT NULL,x DOUBLE NOT NULL,y DOUBLE NOT NULL,z DOUBLE NOT NULL,yaw FLOAT NOT NULL);");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_sudor_progress (uuid VARCHAR(36) PRIMARY KEY,level INTEGER DEFAULT 1,xp INTEGER DEFAULT 0,delivered_jobs INTEGER DEFAULT 0,unpaid_money DOUBLE DEFAULT 0.0,unpaid_xp INTEGER DEFAULT 0,total_money DOUBLE DEFAULT 0.0,unpaid_delivered INTEGER DEFAULT 0);");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_sudor_progress", "level", "INTEGER DEFAULT 1");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_sudor_progress", "xp", "INTEGER DEFAULT 0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_sudor_progress", "delivered_jobs", "INTEGER DEFAULT 0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_sudor_progress", "unpaid_money", "DOUBLE DEFAULT 0.0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_sudor_progress", "unpaid_xp", "INTEGER DEFAULT 0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_sudor_progress", "total_money", "DOUBLE DEFAULT 0.0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_sudor_progress", "unpaid_delivered", "INTEGER DEFAULT 0");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_sudor_destinations (name VARCHAR(64) PRIMARY KEY,world VARCHAR(64) NOT NULL,x DOUBLE NOT NULL,y DOUBLE NOT NULL,z DOUBLE NOT NULL,radius DOUBLE NOT NULL,minigame VARCHAR(32) DEFAULT 'random');");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_sudor_destinations", "minigame", "VARCHAR(32) DEFAULT 'random'");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_sudor_stations (name VARCHAR(64) PRIMARY KEY,type VARCHAR(16) NOT NULL,world VARCHAR(64) NOT NULL,x DOUBLE NOT NULL,y DOUBLE NOT NULL,z DOUBLE NOT NULL,yaw FLOAT NOT NULL);");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_active_job (uuid VARCHAR(36) PRIMARY KEY,active_job VARCHAR(32) DEFAULT NULL);");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_job_config (job_id VARCHAR(32) PRIMARY KEY,title VARCHAR(64) NOT NULL,category VARCHAR(16) NOT NULL,hours_required INT DEFAULT 0,salary VARCHAR(32) DEFAULT '0',difficulty VARCHAR(32) DEFAULT 'Usor',icon VARCHAR(128) DEFAULT 'briefcase',from_color INT DEFAULT -1,to_color INT DEFAULT -1,short_desc VARCHAR(256) DEFAULT '',full_desc TEXT,tasks TEXT,location VARCHAR(128) DEFAULT '',is_active BOOLEAN DEFAULT TRUE);");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_job_config", "on_license_add_cmds", "TEXT");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_job_config", "on_license_remove_cmds", "TEXT");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_job_config", "required_license", "VARCHAR(128)");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_job_config", "has_custom_gps", "BOOLEAN DEFAULT FALSE");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_job_config", "gps_x", "DOUBLE DEFAULT 0.0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_job_config", "gps_y", "DOUBLE DEFAULT 0.0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_job_config", "gps_z", "DOUBLE DEFAULT 0.0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_job_config", "gps_world", "VARCHAR(64) DEFAULT ''");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_padurar_progress (uuid VARCHAR(36) PRIMARY KEY,level INTEGER DEFAULT 1,xp INTEGER DEFAULT 0,unpaid_logs INTEGER DEFAULT 0,unpaid_money DOUBLE DEFAULT 0.0,unpaid_xp INTEGER DEFAULT 0,total_money DOUBLE DEFAULT 0.0);");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_padurar_progress", "unpaid_logs", "INTEGER DEFAULT 0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_padurar_progress", "unpaid_money", "DOUBLE DEFAULT 0.0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_padurar_progress", "unpaid_xp", "INTEGER DEFAULT 0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_padurar_progress", "total_money", "DOUBLE DEFAULT 0.0");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_padurar_zones (name VARCHAR(64) PRIMARY KEY,world VARCHAR(64) NOT NULL,x1 INTEGER NOT NULL,y1 INTEGER NOT NULL,z1 INTEGER NOT NULL,x2 INTEGER NOT NULL,y2 INTEGER NOT NULL,z2 INTEGER NOT NULL);");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_padurar_zones", "x1", "INTEGER DEFAULT 0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_padurar_zones", "y1", "INTEGER DEFAULT 0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_padurar_zones", "z1", "INTEGER DEFAULT 0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_padurar_zones", "x2", "INTEGER DEFAULT 0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_padurar_zones", "y2", "INTEGER DEFAULT 0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_padurar_zones", "z2", "INTEGER DEFAULT 0");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_padurar_stations (name VARCHAR(64) PRIMARY KEY,type VARCHAR(16) NOT NULL,world VARCHAR(64) NOT NULL,x DOUBLE NOT NULL,y DOUBLE NOT NULL,z DOUBLE NOT NULL,yaw FLOAT NOT NULL);");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_padurar_allowed_wood (block_id VARCHAR(128) PRIMARY KEY);");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_miner_progress (uuid VARCHAR(36) PRIMARY KEY,level INTEGER DEFAULT 1,xp INTEGER DEFAULT 0,unpaid_logs INTEGER DEFAULT 0,unpaid_money DOUBLE DEFAULT 0.0,unpaid_xp INTEGER DEFAULT 0,total_money DOUBLE DEFAULT 0.0);");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_miner_progress", "unpaid_logs", "INTEGER DEFAULT 0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_miner_progress", "unpaid_money", "DOUBLE DEFAULT 0.0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_miner_progress", "unpaid_xp", "INTEGER DEFAULT 0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_miner_progress", "total_money", "DOUBLE DEFAULT 0.0");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_miner_zones (name VARCHAR(64) PRIMARY KEY,world VARCHAR(64) NOT NULL,x1 INTEGER NOT NULL,y1 INTEGER NOT NULL,z1 INTEGER NOT NULL,x2 INTEGER NOT NULL,y2 INTEGER NOT NULL,z2 INTEGER NOT NULL);");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_miner_zones", "x1", "INTEGER DEFAULT 0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_miner_zones", "y1", "INTEGER DEFAULT 0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_miner_zones", "z1", "INTEGER DEFAULT 0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_miner_zones", "x2", "INTEGER DEFAULT 0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_miner_zones", "y2", "INTEGER DEFAULT 0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_miner_zones", "z2", "INTEGER DEFAULT 0");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_miner_stations (name VARCHAR(64) PRIMARY KEY,type VARCHAR(16) NOT NULL,world VARCHAR(64) NOT NULL,x DOUBLE NOT NULL,y DOUBLE NOT NULL,z DOUBLE NOT NULL,yaw FLOAT NOT NULL);");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_miner_allowed_wood (block_id VARCHAR(128) PRIMARY KEY);");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_pescar_progress (uuid VARCHAR(36) PRIMARY KEY,level INTEGER DEFAULT 1,xp INTEGER DEFAULT 0,unpaid_fish INTEGER DEFAULT 0,unpaid_money DOUBLE DEFAULT 0.0,unpaid_xp INTEGER DEFAULT 0,total_money DOUBLE DEFAULT 0.0);");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_pescar_progress", "unpaid_fish", "INTEGER DEFAULT 0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_pescar_progress", "unpaid_money", "DOUBLE DEFAULT 0.0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_pescar_progress", "unpaid_xp", "INTEGER DEFAULT 0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_pescar_progress", "total_money", "DOUBLE DEFAULT 0.0");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_pescar_zones (name VARCHAR(64) PRIMARY KEY,world VARCHAR(64) NOT NULL,x1 INTEGER NOT NULL,y1 INTEGER NOT NULL,z1 INTEGER NOT NULL,x2 INTEGER NOT NULL,y2 INTEGER NOT NULL,z2 INTEGER NOT NULL);");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_pescar_stations (name VARCHAR(64) PRIMARY KEY,type VARCHAR(16) NOT NULL,world VARCHAR(64) NOT NULL,x DOUBLE NOT NULL,y DOUBLE NOT NULL,z DOUBLE NOT NULL,yaw FLOAT NOT NULL);");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_pescar_zone_drops (zone_name VARCHAR(64) NOT NULL,item_id VARCHAR(128) NOT NULL,weight INTEGER DEFAULT 10,min_qty INTEGER DEFAULT 1,max_qty INTEGER DEFAULT 1,PRIMARY KEY(zone_name, item_id));");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_coca_progress (uuid VARCHAR(36) PRIMARY KEY,level INTEGER DEFAULT 1,xp INTEGER DEFAULT 0);");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_cavou_locations (name VARCHAR(64) PRIMARY KEY,world VARCHAR(64) NOT NULL,x DOUBLE NOT NULL,y DOUBLE NOT NULL,z DOUBLE NOT NULL);");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_constructor_progress (uuid VARCHAR(36) PRIMARY KEY,level INTEGER DEFAULT 1,xp INTEGER DEFAULT 0,unpaid_money DOUBLE DEFAULT 0.0,unpaid_xp INTEGER DEFAULT 0,total_money DOUBLE DEFAULT 0.0,unpaid_tasks INTEGER DEFAULT 0,total_tasks INTEGER DEFAULT 0);");
                stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_constructor_zones (name VARCHAR(64) PRIMARY KEY,world VARCHAR(64) NOT NULL,x1 DOUBLE NOT NULL,y1 DOUBLE NOT NULL,z1 DOUBLE NOT NULL,x2 DOUBLE NOT NULL,y2 DOUBLE NOT NULL,z2 DOUBLE NOT NULL);");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_constructor_zones", "x1", "DOUBLE DEFAULT 0.0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_constructor_zones", "y1", "DOUBLE DEFAULT 0.0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_constructor_zones", "z1", "DOUBLE DEFAULT 0.0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_constructor_zones", "x2", "DOUBLE DEFAULT 0.0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_constructor_zones", "y2", "DOUBLE DEFAULT 0.0");
                JobDatabase.addColumnIfNotExists(conn, "ejobs_constructor_zones", "z2", "DOUBLE DEFAULT 0.0");
                if (SQLDialectHelper.isMySQL) {
                    try {
                        stmt.execute("ALTER TABLE ejobs_job_config MODIFY COLUMN icon VARCHAR(256) DEFAULT 'briefcase'");
                        EJobs.LOGGER.info("Altered ejobs_job_config icon column to VARCHAR(256) on MySQL.");
                    }
                    catch (SQLException ex) {
                        EJobs.LOGGER.warn("Failed to alter ejobs_job_config icon column (might already be altered): " + ex.getMessage());
                    }
                }
                try {
                    stmt.execute("UPDATE ejobs_active_job SET active_job = 'hoteon' WHERE active_job = 'furt_eoliene'");
                    stmt.execute("DELETE FROM ejobs_job_config WHERE job_id = 'furt_eoliene'");
                }
                catch (SQLException ex) {
                    EJobs.LOGGER.warn("Failed to cleanup obsolete furt_eoliene job entries: " + ex.getMessage());
                }
                try {
                    HunterDatabase.initTables(conn);
                }
                catch (SQLException ex) {
                    EJobs.LOGGER.error("Failed to initialize Hunter database tables", (Throwable)ex);
                }
                EJobs.LOGGER.info("eJobs database tables initialized successfully.");
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to initialize eJobs database tables", (Throwable)e);
            }
            return null;
        });
    }

    private static void addColumnIfNotExists(Connection conn, String table, String column, String definition) {
        block16: {
            try {
                boolean exists = false;
                String catalog = conn.getCatalog();
                try (ResultSet rs = conn.getMetaData().getColumns(catalog, null, table, column);){
                    if (rs.next()) {
                        exists = true;
                    }
                }
                if (exists) break block16;
                try (Statement stmt = conn.createStatement();){
                    stmt.execute("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
                }
            }
            catch (SQLException sQLException) {
                // empty catch block
            }
        }
    }

    public static CompletableFuture<FarmerProgress> getProgress(UUID uuid) {
        return FarmerDatabase.getProgress(uuid);
    }

    public static CompletableFuture<Void> saveProgress(UUID uuid, int level, int xp, int planted, int fertilized, int harvested, double money, int unpaidXp) {
        return FarmerDatabase.saveProgress(uuid, level, xp, planted, fertilized, harvested, money, unpaidXp);
    }

    public static CompletableFuture<Void> incrementUnpaidStats(UUID uuid, int planted, int fertilized, int harvested, double money, int xp) {
        return FarmerDatabase.incrementUnpaidStats(uuid, planted, fertilized, harvested, money, xp);
    }

    public static CompletableFuture<Void> resetProgress(UUID uuid) {
        return FarmerDatabase.resetProgress(uuid);
    }

    public static CompletableFuture<Void> resetUnpaidStats(UUID uuid) {
        return FarmerDatabase.resetUnpaidStats(uuid);
    }

    public static CompletableFuture<Void> rollbackFarmerPayout(UUID uuid, double money, int xp, int planted, int fertilized, int harvested) {
        return FarmerDatabase.rollbackFarmerPayout(uuid, money, xp, planted, fertilized, harvested);
    }

    public static CompletableFuture<Void> resetAllProgress() {
        return FarmerDatabase.resetAllProgress();
    }

    public static CompletableFuture<List<FarmerLandData>> loadLands() {
        return FarmerDatabase.loadLands();
    }

    public static CompletableFuture<Void> saveLand(FarmerLandData land) {
        return FarmerDatabase.saveLand(land);
    }

    public static CompletableFuture<Void> deleteLand(String name) {
        return FarmerDatabase.deleteLand(name);
    }

    public static CompletableFuture<List<StationData>> loadStations() {
        return FarmerDatabase.loadStations();
    }

    public static CompletableFuture<Void> saveStation(StationData station) {
        return FarmerDatabase.saveStation(station);
    }

    public static CompletableFuture<Void> deleteStation(String name) {
        return FarmerDatabase.deleteStation(name);
    }

    public static CompletableFuture<List<SafetyZoneData>> loadSafetyZones() {
        return FarmerDatabase.loadSafetyZones();
    }

    public static CompletableFuture<Void> saveSafetyZone(SafetyZoneData zone) {
        return FarmerDatabase.saveSafetyZone(zone);
    }

    public static CompletableFuture<Void> deleteSafetyZone(String name) {
        return FarmerDatabase.deleteSafetyZone(name);
    }

    public static CompletableFuture<CourierProgress> getCourierProgress(UUID uuid) {
        return CourierDatabase.getCourierProgress(uuid);
    }

    public static CompletableFuture<Void> saveCourierProgress(UUID uuid, int level, int xp) {
        return CourierDatabase.saveCourierProgress(uuid, level, xp);
    }

    public static CompletableFuture<Void> saveCourierProgressAfterClaim(UUID uuid, int level, int xp, double claimedMoney, int claimedXp, int claimedDelivered) {
        return CourierDatabase.saveCourierProgressAfterClaim(uuid, level, xp, claimedMoney, claimedXp, claimedDelivered);
    }

    public static CompletableFuture<Void> updateCourierLevelAndXp(UUID uuid, int level, int xp) {
        return CourierDatabase.updateLevelAndXp(uuid, level, xp);
    }

    public static CompletableFuture<Void> saveCourierProgress(UUID uuid, int level, int xp, int delivered, double money, int unpaidXp, double totalMoney, int unpaidDelivered) {
        return CourierDatabase.saveCourierProgress(uuid, level, xp, delivered, money, unpaidXp, totalMoney, unpaidDelivered);
    }

    public static CompletableFuture<Void> incrementCourierStats(UUID uuid, int delivered, double money, int xp) {
        return CourierDatabase.incrementCourierStats(uuid, delivered, money, xp);
    }

    public static CompletableFuture<Void> resetCourierUnpaidStats(UUID uuid) {
        return CourierDatabase.resetCourierUnpaidStats(uuid);
    }

    public static CompletableFuture<Void> rollbackCourierPayout(UUID uuid, double money, int xp, int unpaidDelivered) {
        return CourierDatabase.rollbackCourierPayout(uuid, money, xp, unpaidDelivered);
    }

    public static CompletableFuture<List<CourierDestinationData>> loadCourierDestinations() {
        return CourierDatabase.loadCourierDestinations();
    }

    public static CompletableFuture<Void> saveCourierDestination(CourierDestinationData dest) {
        return CourierDatabase.saveCourierDestination(dest);
    }

    public static CompletableFuture<Void> deleteCourierDestination(String name) {
        return CourierDatabase.deleteCourierDestination(name);
    }

    public static CompletableFuture<List<CourierChestData>> loadCourierChests() {
        return CourierDatabase.loadCourierChests();
    }

    public static CompletableFuture<Void> saveCourierChest(CourierChestData chest) {
        return CourierDatabase.saveCourierChest(chest);
    }

    public static CompletableFuture<Void> deleteCourierChest(String name) {
        return CourierDatabase.deleteCourierChest(name);
    }

    public static CompletableFuture<List<CourierStationData>> loadCourierStations() {
        return CourierDatabase.loadCourierStations();
    }

    public static CompletableFuture<Void> saveCourierStation(CourierStationData station) {
        return CourierDatabase.saveCourierStation(station);
    }

    public static CompletableFuture<Void> deleteCourierStation(String name) {
        return CourierDatabase.deleteCourierStation(name);
    }

    public static CompletableFuture<TiristProgress> getTiristProgress(UUID uuid) {
        return TiristDatabase.getTiristProgress(uuid);
    }

    public static CompletableFuture<CocaProgress> getCocaProgress(UUID uuid) {
        return CocaDatabase.getProgress(uuid);
    }

    public static CompletableFuture<Void> saveCocaProgress(UUID uuid, int level, int xp) {
        return CocaDatabase.saveProgress(uuid, level, xp);
    }

    public static CompletableFuture<Void> saveTiristProgress(UUID uuid, int level, int xp) {
        return TiristDatabase.saveTiristProgress(uuid, level, xp);
    }

    public static CompletableFuture<Void> saveTiristProgressAfterClaim(UUID uuid, int level, int xp, double claimedMoney, int claimedXp, int claimedDelivered) {
        return TiristDatabase.saveTiristProgressAfterClaim(uuid, level, xp, claimedMoney, claimedXp, claimedDelivered);
    }

    public static CompletableFuture<Void> updateTiristLevelAndXp(UUID uuid, int level, int xp) {
        return TiristDatabase.updateLevelAndXp(uuid, level, xp);
    }

    public static CompletableFuture<Void> saveTiristProgress(UUID uuid, int level, int xp, int delivered, double money, int unpaidXp, double totalMoney, int unpaidDelivered) {
        return TiristDatabase.saveTiristProgress(uuid, level, xp, delivered, money, unpaidXp, totalMoney, unpaidDelivered);
    }

    public static CompletableFuture<Void> incrementTiristStats(UUID uuid, int delivered, double money, int xp) {
        return TiristDatabase.incrementTiristStats(uuid, delivered, money, xp);
    }

    public static CompletableFuture<Void> resetTiristUnpaidStats(UUID uuid) {
        return TiristDatabase.resetTiristUnpaidStats(uuid);
    }

    public static CompletableFuture<Void> rollbackTiristPayout(UUID uuid, double money, int xp, int unpaidDelivered) {
        return TiristDatabase.rollbackTiristPayout(uuid, money, xp, unpaidDelivered);
    }

    public static CompletableFuture<List<TiristDestinationData>> loadTiristDestinations() {
        return TiristDatabase.loadTiristDestinations();
    }

    public static CompletableFuture<Void> saveTiristDestination(TiristDestinationData dest) {
        return TiristDatabase.saveTiristDestination(dest);
    }

    public static CompletableFuture<Void> deleteTiristDestination(String name) {
        return TiristDatabase.deleteTiristDestination(name);
    }

    public static CompletableFuture<List<TiristStationData>> loadTiristStations() {
        return TiristDatabase.loadTiristStations();
    }

    public static CompletableFuture<Void> saveTiristStation(TiristStationData station) {
        return TiristDatabase.saveTiristStation(station);
    }

    public static CompletableFuture<Void> deleteTiristStation(String name) {
        return TiristDatabase.deleteTiristStation(name);
    }

    public static CompletableFuture<PizzaChefProgress> getPizzaChefProgress(UUID uuid) {
        return PizzaChefDatabase.getPizzaChefProgress(uuid);
    }

    public static CompletableFuture<Void> savePizzaChefProgress(UUID uuid, int level, int xp) {
        return PizzaChefDatabase.savePizzaChefProgress(uuid, level, xp);
    }

    public static CompletableFuture<Void> savePizzaChefProgressAfterClaim(UUID uuid, int level, int xp, double claimedMoney, int claimedXp, int claimedDelivered) {
        return PizzaChefDatabase.savePizzaChefProgressAfterClaim(uuid, level, xp, claimedMoney, claimedXp, claimedDelivered);
    }

    public static CompletableFuture<Void> updatePizzaChefLevelAndXp(UUID uuid, int level, int xp) {
        return PizzaChefDatabase.updateLevelAndXp(uuid, level, xp);
    }

    public static CompletableFuture<Void> savePizzaChefProgress(UUID uuid, int level, int xp, int delivered, double money, int unpaidXp, double totalMoney, int unpaidDelivered) {
        return PizzaChefDatabase.savePizzaChefProgress(uuid, level, xp, delivered, money, unpaidXp, totalMoney, unpaidDelivered);
    }

    public static CompletableFuture<Void> savePizzaChefProgress(UUID uuid, int level, int xp, int delivered, double money, int unpaidXp, double totalMoney, int unpaidDelivered, int stockDough, int stockSauce, int stockCheese, int stockToppings, int upgradeEngine, int upgradeThermal, int upgradeNeon) {
        return PizzaChefDatabase.savePizzaChefProgress(uuid, level, xp, delivered, money, unpaidXp, totalMoney, unpaidDelivered, stockDough, stockSauce, stockCheese, stockToppings, upgradeEngine, upgradeThermal, upgradeNeon);
    }

    public static CompletableFuture<Void> updatePizzaChefStock(UUID uuid, int dough, int sauce, int cheese, int toppings) {
        return PizzaChefDatabase.updatePizzaChefStock(uuid, dough, sauce, cheese, toppings);
    }

    public static CompletableFuture<Void> buyPizzaChefUpgrade(UUID uuid, String upgradeType, int levelValue) {
        return PizzaChefDatabase.buyPizzaChefUpgrade(uuid, upgradeType, levelValue);
    }

    public static CompletableFuture<Void> incrementPizzaChefStats(UUID uuid, int delivered, double money, int xp) {
        return PizzaChefDatabase.incrementPizzaChefStats(uuid, delivered, money, xp);
    }

    public static CompletableFuture<Void> resetPizzaChefUnpaidStats(UUID uuid) {
        return PizzaChefDatabase.resetPizzaChefUnpaidStats(uuid);
    }

    public static CompletableFuture<Void> rollbackPizzaChefPayout(UUID uuid, double money, int xp, int unpaidDelivered) {
        return PizzaChefDatabase.rollbackPizzaChefPayout(uuid, money, xp, unpaidDelivered);
    }

    public static CompletableFuture<List<PizzaChefDestinationData>> loadPizzaChefDestinations() {
        return PizzaChefDatabase.loadPizzaChefDestinations();
    }

    public static CompletableFuture<Void> savePizzaChefDestination(PizzaChefDestinationData dest) {
        return PizzaChefDatabase.savePizzaChefDestination(dest);
    }

    public static CompletableFuture<Void> deletePizzaChefDestination(String name) {
        return PizzaChefDatabase.deletePizzaChefDestination(name);
    }

    public static CompletableFuture<List<PizzaChefStationData>> loadPizzaChefStations() {
        return PizzaChefDatabase.loadPizzaChefStations();
    }

    public static CompletableFuture<Void> savePizzaChefStation(PizzaChefStationData station) {
        return PizzaChefDatabase.savePizzaChefStation(station);
    }

    public static CompletableFuture<Void> deletePizzaChefStation(String name) {
        return PizzaChefDatabase.deletePizzaChefStation(name);
    }

    public static CompletableFuture<ElectricianProgress> getElectricianProgress(UUID uuid) {
        return ElectricianDatabase.getElectricianProgress(uuid);
    }

    public static CompletableFuture<Void> saveElectricianProgress(UUID uuid, int level, int xp) {
        return ElectricianDatabase.saveElectricianProgress(uuid, level, xp);
    }

    public static CompletableFuture<Void> saveElectricianProgressAfterClaim(UUID uuid, int level, int xp, double claimedMoney, int claimedXp, int claimedDelivered) {
        return ElectricianDatabase.saveElectricianProgressAfterClaim(uuid, level, xp, claimedMoney, claimedXp, claimedDelivered);
    }

    public static CompletableFuture<Void> updateElectricianLevelAndXp(UUID uuid, int level, int xp) {
        return ElectricianDatabase.updateLevelAndXp(uuid, level, xp);
    }

    public static CompletableFuture<Void> saveElectricianProgress(UUID uuid, int level, int xp, int delivered, double money, int unpaidXp, double totalMoney, int unpaidDelivered) {
        return ElectricianDatabase.saveElectricianProgress(uuid, level, xp, delivered, money, unpaidXp, totalMoney, unpaidDelivered);
    }

    public static CompletableFuture<Void> incrementElectricianStats(UUID uuid, int delivered, double money, int xp) {
        return ElectricianDatabase.incrementElectricianStats(uuid, delivered, money, xp);
    }

    public static CompletableFuture<Void> resetElectricianUnpaidStats(UUID uuid) {
        return ElectricianDatabase.resetElectricianUnpaidStats(uuid);
    }

    public static CompletableFuture<Void> rollbackElectricianPayout(UUID uuid, double money, int xp, int unpaidDelivered) {
        return ElectricianDatabase.rollbackElectricianPayout(uuid, money, xp, unpaidDelivered);
    }

    public static CompletableFuture<List<ElectricianDestinationData>> loadElectricianDestinations() {
        return ElectricianDatabase.loadElectricianDestinations();
    }

    public static CompletableFuture<Void> saveElectricianDestination(ElectricianDestinationData dest) {
        return ElectricianDatabase.saveElectricianDestination(dest);
    }

    public static CompletableFuture<Void> deleteElectricianDestination(String name) {
        return ElectricianDatabase.deleteElectricianDestination(name);
    }

    public static CompletableFuture<List<ElectricianStationData>> loadElectricianStations() {
        return ElectricianDatabase.loadElectricianStations();
    }

    public static CompletableFuture<Void> saveElectricianStation(ElectricianStationData station) {
        return ElectricianDatabase.saveElectricianStation(station);
    }

    public static CompletableFuture<Void> deleteElectricianStation(String name) {
        return ElectricianDatabase.deleteElectricianStation(name);
    }

    public static CompletableFuture<GunoierProgress> getGunoierProgress(UUID uuid) {
        return GunoierDatabase.getGunoierProgress(uuid);
    }

    public static CompletableFuture<Void> saveGunoierProgress(UUID uuid, int level, int xp) {
        return GunoierDatabase.saveGunoierProgress(uuid, level, xp);
    }

    public static CompletableFuture<Void> saveGunoierProgressAfterClaim(UUID uuid, int level, int xp, double claimedMoney, int claimedXp, int claimedDelivered, int claimedNightDelivered) {
        return GunoierDatabase.saveGunoierProgressAfterClaim(uuid, level, xp, claimedMoney, claimedXp, claimedDelivered, claimedNightDelivered);
    }

    public static CompletableFuture<Void> rollbackGunoierPayout(UUID uuid, int prevLevel, int prevXp, double claimedMoney, int claimedXp, int claimedDelivered, int claimedNightDelivered) {
        return GunoierDatabase.rollbackGunoierPayout(uuid, prevLevel, prevXp, claimedMoney, claimedXp, claimedDelivered, claimedNightDelivered);
    }

    public static CompletableFuture<Void> updateGunoierLevelAndXp(UUID uuid, int level, int xp) {
        return GunoierDatabase.updateLevelAndXp(uuid, level, xp);
    }

    public static CompletableFuture<Void> saveGunoierProgress(UUID uuid, int level, int xp, int delivered, double money, int unpaidXp, double totalMoney, int unpaidDelivered, int unpaidNightDelivered) {
        return GunoierDatabase.saveGunoierProgress(uuid, level, xp, delivered, money, unpaidXp, totalMoney, unpaidDelivered, unpaidNightDelivered);
    }

    public static CompletableFuture<Void> incrementGunoierStats(UUID uuid, int delivered, int nightDelivered, double money, int xp) {
        return GunoierDatabase.incrementGunoierStats(uuid, delivered, nightDelivered, money, xp);
    }

    public static CompletableFuture<Void> resetGunoierUnpaidStats(UUID uuid) {
        return GunoierDatabase.resetGunoierUnpaidStats(uuid);
    }

    public static CompletableFuture<Void> rollbackGunoierPayout(UUID uuid, double money, int xp, int unpaidDelivered, int unpaidNightDelivered) {
        return GunoierDatabase.rollbackGunoierPayout(uuid, money, xp, unpaidDelivered, unpaidNightDelivered);
    }

    public static CompletableFuture<List<GunoierDestinationData>> loadGunoierDestinations() {
        return GunoierDatabase.loadGunoierDestinations();
    }

    public static CompletableFuture<Void> saveGunoierDestination(GunoierDestinationData dest) {
        return GunoierDatabase.saveGunoierDestination(dest);
    }

    public static CompletableFuture<Void> deleteGunoierDestination(String name) {
        return GunoierDatabase.deleteGunoierDestination(name);
    }

    public static CompletableFuture<List<GunoierStationData>> loadGunoierStations() {
        return GunoierDatabase.loadGunoierStations();
    }

    public static CompletableFuture<Void> saveGunoierStation(GunoierStationData station) {
        return GunoierDatabase.saveGunoierStation(station);
    }

    public static CompletableFuture<Void> deleteGunoierStation(String name) {
        return GunoierDatabase.deleteGunoierStation(name);
    }

    public static CompletableFuture<SudorProgress> getSudorProgress(UUID uuid) {
        return SudorDatabase.getSudorProgress(uuid);
    }

    public static CompletableFuture<Void> saveSudorProgress(UUID uuid, int level, int xp) {
        return SudorDatabase.saveSudorProgress(uuid, level, xp);
    }

    public static CompletableFuture<Void> saveSudorProgressAfterClaim(UUID uuid, int level, int xp, double claimedMoney, int claimedXp, int claimedDelivered) {
        return SudorDatabase.saveSudorProgressAfterClaim(uuid, level, xp, claimedMoney, claimedXp, claimedDelivered);
    }

    public static CompletableFuture<Void> updateSudorLevelAndXp(UUID uuid, int level, int xp) {
        return SudorDatabase.updateLevelAndXp(uuid, level, xp);
    }

    public static CompletableFuture<Void> saveSudorProgress(UUID uuid, int level, int xp, int delivered, double money, int unpaidXp, double totalMoney, int unpaidDelivered) {
        return SudorDatabase.saveSudorProgress(uuid, level, xp, delivered, money, unpaidXp, totalMoney, unpaidDelivered);
    }

    public static CompletableFuture<Void> incrementSudorStats(UUID uuid, int delivered, double money, int xp) {
        return SudorDatabase.incrementSudorStats(uuid, delivered, money, xp);
    }

    public static CompletableFuture<Void> resetSudorUnpaidStats(UUID uuid) {
        return SudorDatabase.resetSudorUnpaidStats(uuid);
    }

    public static CompletableFuture<Void> rollbackSudorPayout(UUID uuid, double money, int xp, int unpaidDelivered) {
        return SudorDatabase.rollbackSudorPayout(uuid, money, xp, unpaidDelivered);
    }

    public static CompletableFuture<List<SudorDestinationData>> loadSudorDestinations() {
        return SudorDatabase.loadSudorDestinations();
    }

    public static CompletableFuture<Void> saveSudorDestination(SudorDestinationData dest) {
        return SudorDatabase.saveSudorDestination(dest);
    }

    public static CompletableFuture<Void> deleteSudorDestination(String name) {
        return SudorDatabase.deleteSudorDestination(name);
    }

    public static CompletableFuture<List<SudorStationData>> loadSudorStations() {
        return SudorDatabase.loadSudorStations();
    }

    public static CompletableFuture<Void> saveSudorStation(SudorStationData station) {
        return SudorDatabase.saveSudorStation(station);
    }

    public static CompletableFuture<Void> deleteSudorStation(String name) {
        return SudorDatabase.deleteSudorStation(name);
    }

    public static String getActiveJobCached(UUID uuid) {
        if (uuid == null) {
            return null;
        }
        return activeJobCache.get(uuid);
    }

    public static boolean isJobActive(UUID uuid, String jobId) {
        if (uuid == null || jobId == null) {
            return false;
        }
        String active = activeJobCache.get(uuid);
        return active != null && active.equalsIgnoreCase(jobId);
    }

    public static void clearPlayerFromCache(UUID uuid) {
        if (uuid != null) {
            activeJobCache.remove(uuid);
        }
    }

    public static CompletableFuture<String> getActiveJob(UUID uuid) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "SELECT active_job FROM ejobs_active_job WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                try (ResultSet rs = pstmt.executeQuery();){
                    if (rs.next()) {
                        String job = rs.getString("active_job");
                        if (job != null) {
                            activeJobCache.put(uuid, job);
                        } else {
                            activeJobCache.remove(uuid);
                        }
                        String string = job;
                        return string;
                    }
                }
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to fetch active job for " + String.valueOf(uuid), (Throwable)e);
            }
            activeJobCache.remove(uuid);
            return null;
        });
    }

    public static CompletableFuture<Void> setActiveJob(UUID uuid, String jobId) {
        if (jobId != null && !jobId.isEmpty()) {
            activeJobCache.put(uuid, jobId);
        } else {
            activeJobCache.remove(uuid);
        }
        return DatabaseManager.queryAsync(conn -> {
            String sql = "INSERT INTO ejobs_active_job (uuid, active_job) VALUES (?, ?) ON CONFLICT(uuid) DO UPDATE SET active_job = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                pstmt.setString(2, jobId);
                pstmt.setString(3, jobId);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to set active job for " + String.valueOf(uuid), (Throwable)e);
            }
            return null;
        });
    }

    public static CompletableFuture<List<Job>> loadJobsConfig() {
        return DatabaseManager.queryAsync(conn -> {
            ArrayList<Job> list = new ArrayList<Job>();
            String sql = "SELECT job_id, title, category, hours_required, salary, difficulty, icon, from_color, to_color, short_desc, full_desc, tasks, location, is_active, on_license_add_cmds, on_license_remove_cmds, required_license, has_custom_gps, gps_x, gps_y, gps_z, gps_world FROM ejobs_job_config";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);
                 ResultSet rs = pstmt.executeQuery();){
                while (rs.next()) {
                    String serializedTasks = rs.getString("tasks");
                    ArrayList<String> tasks = new ArrayList();
                    if (serializedTasks != null && !serializedTasks.isEmpty()) {
                        tasks = new ArrayList<String>(Arrays.asList(serializedTasks.split("\\|\\|")));
                    }
                    String serializedAddCmds = rs.getString("on_license_add_cmds");
                    ArrayList<String> addCmds = new ArrayList();
                    if (serializedAddCmds != null && !serializedAddCmds.isEmpty()) {
                        addCmds = new ArrayList<String>(Arrays.asList(serializedAddCmds.split("\\|\\|")));
                    }
                    String serializedRemoveCmds = rs.getString("on_license_remove_cmds");
                    ArrayList<String> removeCmds = new ArrayList();
                    if (serializedRemoveCmds != null && !serializedRemoveCmds.isEmpty()) {
                        removeCmds = new ArrayList<String>(Arrays.asList(serializedRemoveCmds.split("\\|\\|")));
                    }
                    Job job = new Job(rs.getString("job_id"), rs.getString("title"), rs.getString("category"), rs.getInt("hours_required"), rs.getString("salary"), rs.getString("difficulty"), rs.getString("icon"), rs.getInt("from_color"), rs.getInt("to_color"), rs.getString("short_desc"), rs.getString("full_desc"), tasks, rs.getString("location"), rs.getBoolean("is_active"), addCmds, removeCmds, rs.getString("required_license"));
                    job.hasCustomGps = rs.getBoolean("has_custom_gps");
                    job.gpsX = rs.getDouble("gps_x");
                    job.gpsY = rs.getDouble("gps_y");
                    job.gpsZ = rs.getDouble("gps_z");
                    job.gpsWorld = rs.getString("gps_world");
                    list.add(job);
                }
                try (Statement stmt = conn.createStatement();){
                    stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_padurar_allowed_wood (block_id VARCHAR(128) PRIMARY KEY);");
                }
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to load jobs config from DB", (Throwable)e);
            }
            return list;
        });
    }

    public static CompletableFuture<Void> saveJobConfig(Job job) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "INSERT INTO ejobs_job_config (job_id, title, category, hours_required, salary, difficulty, icon, from_color, to_color, short_desc, full_desc, tasks, location, is_active, on_license_add_cmds, on_license_remove_cmds, required_license, has_custom_gps, gps_x, gps_y, gps_z, gps_world) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) ON CONFLICT(job_id) DO UPDATE SET title = ?, category = ?, hours_required = ?, salary = ?, difficulty = ?, icon = ?, from_color = ?, to_color = ?, short_desc = ?, full_desc = ?, tasks = ?, location = ?, is_active = ?, on_license_add_cmds = ?, on_license_remove_cmds = ?, required_license = ?, has_custom_gps = ?, gps_x = ?, gps_y = ?, gps_z = ?, gps_world = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                String serializedTasks = String.join((CharSequence)"||", job.tasks);
                String serializedAddCmds = String.join((CharSequence)"||", job.onLicenseAddCommands);
                String serializedRemoveCmds = String.join((CharSequence)"||", job.onLicenseRemoveCommands);
                pstmt.setString(1, job.id);
                pstmt.setString(2, job.title);
                pstmt.setString(3, job.category);
                pstmt.setInt(4, job.hoursRequired);
                pstmt.setString(5, job.salary);
                pstmt.setString(6, job.difficulty);
                pstmt.setString(7, job.icon);
                pstmt.setInt(8, job.fromColor);
                pstmt.setInt(9, job.toColor);
                pstmt.setString(10, job.shortDesc);
                pstmt.setString(11, job.fullDesc);
                pstmt.setString(12, serializedTasks);
                pstmt.setString(13, job.location);
                pstmt.setBoolean(14, job.isActive);
                pstmt.setString(15, serializedAddCmds);
                pstmt.setString(16, serializedRemoveCmds);
                pstmt.setString(17, job.requiredLicense != null ? job.requiredLicense : "");
                pstmt.setBoolean(18, job.hasCustomGps);
                pstmt.setDouble(19, job.gpsX);
                pstmt.setDouble(20, job.gpsY);
                pstmt.setDouble(21, job.gpsZ);
                pstmt.setString(22, job.gpsWorld != null ? job.gpsWorld : "");
                pstmt.setString(23, job.title);
                pstmt.setString(24, job.category);
                pstmt.setInt(25, job.hoursRequired);
                pstmt.setString(26, job.salary);
                pstmt.setString(27, job.difficulty);
                pstmt.setString(28, job.icon);
                pstmt.setInt(29, job.fromColor);
                pstmt.setInt(30, job.toColor);
                pstmt.setString(31, job.shortDesc);
                pstmt.setString(32, job.fullDesc);
                pstmt.setString(33, serializedTasks);
                pstmt.setString(34, job.location);
                pstmt.setBoolean(35, job.isActive);
                pstmt.setString(36, serializedAddCmds);
                pstmt.setString(37, serializedRemoveCmds);
                pstmt.setString(38, job.requiredLicense != null ? job.requiredLicense : "");
                pstmt.setBoolean(39, job.hasCustomGps);
                pstmt.setDouble(40, job.gpsX);
                pstmt.setDouble(41, job.gpsY);
                pstmt.setDouble(42, job.gpsZ);
                pstmt.setString(43, job.gpsWorld != null ? job.gpsWorld : "");
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to save job config to DB: " + job.id, (Throwable)e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> deleteJobConfig(String jobId) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "DELETE FROM ejobs_job_config WHERE job_id = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, jobId);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to delete job config from DB: " + jobId, (Throwable)e);
            }
            return null;
        });
    }

    public static CompletableFuture<PadurarProgress> getPadurarProgress(UUID uuid) {
        return PadurarDatabase.getPadurarProgress(uuid);
    }

    public static CompletableFuture<Void> savePadurarProgress(UUID uuid, int level, int xp) {
        return PadurarDatabase.savePadurarProgress(uuid, level, xp);
    }

    public static CompletableFuture<Void> savePadurarProgressAfterClaim(UUID uuid, int level, int xp, double claimedMoney, int claimedXp, int claimedLogs) {
        return PadurarDatabase.savePadurarProgressAfterClaim(uuid, level, xp, claimedMoney, claimedXp, claimedLogs);
    }

    public static CompletableFuture<Void> updatePadurarLevelAndXp(UUID uuid, int level, int xp) {
        return PadurarDatabase.updateLevelAndXp(uuid, level, xp);
    }

    public static CompletableFuture<Void> savePadurarProgress(UUID uuid, int level, int xp, int logs, double money, int unpaidXp, double totalMoney) {
        return PadurarDatabase.savePadurarProgress(uuid, level, xp, logs, money, unpaidXp, totalMoney);
    }

    public static CompletableFuture<Void> incrementPadurarStats(UUID uuid, int logs, double money, int xp) {
        return PadurarDatabase.incrementPadurarStats(uuid, logs, money, xp);
    }

    public static CompletableFuture<Void> resetPadurarUnpaidStats(UUID uuid) {
        return PadurarDatabase.resetPadurarUnpaidStats(uuid);
    }

    public static CompletableFuture<Void> rollbackPadurarPayout(UUID uuid, double money, int xp, int unpaidLogs) {
        return PadurarDatabase.rollbackPadurarPayout(uuid, money, xp, unpaidLogs);
    }

    public static CompletableFuture<List<PadurarZoneData>> loadPadurarZones() {
        return PadurarDatabase.loadPadurarZones();
    }

    public static CompletableFuture<Void> savePadurarZone(PadurarZoneData zone) {
        return PadurarDatabase.savePadurarZone(zone);
    }

    public static CompletableFuture<Void> deletePadurarZone(String name) {
        return PadurarDatabase.deletePadurarZone(name);
    }

    public static CompletableFuture<List<StationData>> loadPadurarStations() {
        return PadurarDatabase.loadPadurarStations();
    }

    public static CompletableFuture<Void> savePadurarStation(StationData station) {
        return PadurarDatabase.savePadurarStation(station);
    }

    public static CompletableFuture<Void> deletePadurarStation(String name) {
        return PadurarDatabase.deletePadurarStation(name);
    }

    public static CompletableFuture<List<String>> loadPadurarAllowedWoodTypes() {
        return PadurarDatabase.loadAllowedWoodTypes();
    }

    public static CompletableFuture<Void> savePadurarAllowedWoodType(String blockId) {
        return PadurarDatabase.saveAllowedWoodType(blockId);
    }

    public static CompletableFuture<Void> deletePadurarAllowedWoodType(String blockId) {
        return PadurarDatabase.deleteAllowedWoodType(blockId);
    }

    public static CompletableFuture<MinerProgress> getMinerProgress(UUID uuid) {
        return MinerDatabase.getMinerProgress(uuid);
    }

    public static CompletableFuture<Void> saveMinerProgress(UUID uuid, int level, int xp) {
        return MinerDatabase.saveMinerProgress(uuid, level, xp);
    }

    public static CompletableFuture<Void> saveMinerProgressAfterClaim(UUID uuid, int level, int xp, double claimedMoney, int claimedXp, int claimedLogs) {
        return MinerDatabase.saveMinerProgressAfterClaim(uuid, level, xp, claimedMoney, claimedXp, claimedLogs);
    }

    public static CompletableFuture<Void> updateMinerLevelAndXp(UUID uuid, int level, int xp) {
        return MinerDatabase.updateLevelAndXp(uuid, level, xp);
    }

    public static CompletableFuture<Void> saveMinerProgress(UUID uuid, int level, int xp, int logs, double money, int unpaidXp, double totalMoney) {
        return MinerDatabase.saveMinerProgress(uuid, level, xp, logs, money, unpaidXp, totalMoney);
    }

    public static CompletableFuture<Void> incrementMinerStats(UUID uuid, int logs, double money, int xp) {
        return MinerDatabase.incrementMinerStats(uuid, logs, money, xp);
    }

    public static CompletableFuture<Void> resetMinerUnpaidStats(UUID uuid) {
        return MinerDatabase.resetMinerUnpaidStats(uuid);
    }

    public static CompletableFuture<Void> rollbackMinerPayout(UUID uuid, double money, int xp, int unpaidLogs) {
        return MinerDatabase.rollbackMinerPayout(uuid, money, xp, unpaidLogs);
    }

    public static CompletableFuture<List<MinerZoneData>> loadMinerZones() {
        return MinerDatabase.loadMinerZones();
    }

    public static CompletableFuture<Void> saveMinerZone(MinerZoneData zone) {
        return MinerDatabase.saveMinerZone(zone);
    }

    public static CompletableFuture<Void> deleteMinerZone(String name) {
        return MinerDatabase.deleteMinerZone(name);
    }

    public static CompletableFuture<List<StationData>> loadMinerStations() {
        return MinerDatabase.loadMinerStations();
    }

    public static CompletableFuture<Void> saveMinerStation(StationData station) {
        return MinerDatabase.saveMinerStation(station);
    }

    public static CompletableFuture<Void> deleteMinerStation(String name) {
        return MinerDatabase.deleteMinerStation(name);
    }

    public static CompletableFuture<List<String>> loadMinerAllowedOreTypes() {
        return MinerDatabase.loadAllowedOreTypes();
    }

    public static CompletableFuture<Void> saveMinerAllowedOreType(String blockId) {
        return MinerDatabase.saveAllowedOreType(blockId);
    }

    public static CompletableFuture<Void> deleteMinerAllowedOreType(String blockId) {
        return MinerDatabase.deleteAllowedOreType(blockId);
    }

    @Deprecated
    public static CompletableFuture<List<String>> loadMinerAllowedWoodTypes() {
        return JobDatabase.loadMinerAllowedOreTypes();
    }

    @Deprecated
    public static CompletableFuture<Void> saveMinerAllowedWoodType(String blockId) {
        return JobDatabase.saveMinerAllowedOreType(blockId);
    }

    @Deprecated
    public static CompletableFuture<Void> deleteMinerAllowedWoodType(String blockId) {
        return JobDatabase.deleteMinerAllowedOreType(blockId);
    }

    public static CompletableFuture<PescarProgress> getPescarProgress(UUID uuid) {
        return PescarDatabase.getPescarProgress(uuid);
    }

    public static CompletableFuture<Void> savePescarProgress(UUID uuid, int level, int xp) {
        return PescarDatabase.savePescarProgress(uuid, level, xp);
    }

    public static CompletableFuture<Void> savePescarProgressAfterClaim(UUID uuid, int level, int xp, double claimedMoney, int claimedXp, int claimedFish) {
        return PescarDatabase.savePescarProgressAfterClaim(uuid, level, xp, claimedMoney, claimedXp, claimedFish);
    }

    public static CompletableFuture<Void> updatePescarLevelAndXp(UUID uuid, int level, int xp) {
        return PescarDatabase.updateLevelAndXp(uuid, level, xp);
    }

    public static CompletableFuture<Void> savePescarProgress(UUID uuid, int level, int xp, int fish, double money, int unpaidXp, double totalMoney) {
        return PescarDatabase.savePescarProgress(uuid, level, xp, fish, money, unpaidXp, totalMoney);
    }

    public static CompletableFuture<Void> incrementPescarStats(UUID uuid, int fish, double money, int xp) {
        return PescarDatabase.incrementPescarStats(uuid, fish, money, xp);
    }

    public static CompletableFuture<Void> resetPescarUnpaidStats(UUID uuid) {
        return PescarDatabase.resetPescarUnpaidStats(uuid);
    }

    public static CompletableFuture<Void> rollbackPescarPayout(UUID uuid, double money, int xp, int unpaidFish) {
        return PescarDatabase.rollbackPescarPayout(uuid, money, xp, unpaidFish);
    }

    public static CompletableFuture<List<PescarZoneData>> loadPescarZones() {
        return PescarDatabase.loadPescarZones();
    }

    public static CompletableFuture<Void> savePescarZone(PescarZoneData zone) {
        return PescarDatabase.savePescarZone(zone);
    }

    public static CompletableFuture<Void> deletePescarZone(String name) {
        return PescarDatabase.deletePescarZone(name);
    }

    public static CompletableFuture<List<StationData>> loadPescarStations() {
        return PescarDatabase.loadPescarStations();
    }

    public static CompletableFuture<Void> savePescarStation(StationData station) {
        return PescarDatabase.savePescarStation(station);
    }

    public static CompletableFuture<Void> deletePescarStation(String name) {
        return PescarDatabase.deletePescarStation(name);
    }

    public static CompletableFuture<List<PescarDropData>> loadPescarZoneDrops(String zoneName) {
        return PescarDatabase.loadPescarZoneDrops(zoneName);
    }

    public static CompletableFuture<Void> savePescarZoneDrop(String zoneName, String itemId, int weight, int minQty, int maxQty) {
        return PescarDatabase.savePescarZoneDrop(zoneName, itemId, weight, minQty, maxQty);
    }

    public static CompletableFuture<Void> deletePescarZoneDrop(String zoneName, String itemId) {
        return PescarDatabase.deletePescarZoneDrop(zoneName, itemId);
    }

    public static CompletableFuture<List<GraveLocationData>> loadGraveLocations() {
        return DatabaseManager.queryAsync(conn -> {
            ArrayList<GraveLocationData> list = new ArrayList<GraveLocationData>();
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT * FROM ejobs_cavou_locations");){
                while (rs.next()) {
                    list.add(new GraveLocationData(rs.getString("name"), rs.getString("world"), rs.getDouble("x"), rs.getDouble("y"), rs.getDouble("z")));
                }
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to load grave locations", (Throwable)e);
            }
            return list;
        });
    }

    public static CompletableFuture<Void> saveGraveLocation(GraveLocationData grave) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "INSERT OR REPLACE INTO ejobs_cavou_locations (name, world, x, y, z) VALUES (?, ?, ?, ?, ?)";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, grave.name);
                pstmt.setString(2, grave.world);
                pstmt.setDouble(3, grave.x);
                pstmt.setDouble(4, grave.y);
                pstmt.setDouble(5, grave.z);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to save grave location", (Throwable)e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> deleteGraveLocation(String name) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "DELETE FROM ejobs_cavou_locations WHERE name = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, name);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to delete grave location", (Throwable)e);
            }
            return null;
        });
    }

    public static class FarmerLandData {
        public final String name;
        public final String world;
        public final int x1;
        public final int y1;
        public final int z1;
        public final int x2;
        public final int y2;
        public final int z2;

        public FarmerLandData(String name, String world, int x1, int y1, int z1, int x2, int y2, int z2) {
            this.name = name;
            this.world = world;
            this.x1 = x1;
            this.y1 = y1;
            this.z1 = z1;
            this.x2 = x2;
            this.y2 = y2;
            this.z2 = z2;
        }
    }

    public static class StationData {
        public final String name;
        public final String type;
        public final String world;
        public final double x;
        public final double y;
        public final double z;
        public final float yaw;

        public StationData(String name, String type, String world, double x, double y, double z, float yaw) {
            this.name = name;
            this.type = type;
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
        }
    }

    public static class SafetyZoneData {
        public final String name;
        public final String world;
        public final int x1;
        public final int y1;
        public final int z1;
        public final int x2;
        public final int y2;
        public final int z2;

        public SafetyZoneData(String name, String world, int x1, int y1, int z1, int x2, int y2, int z2) {
            this.name = name;
            this.world = world;
            this.x1 = x1;
            this.y1 = y1;
            this.z1 = z1;
            this.x2 = x2;
            this.y2 = y2;
            this.z2 = z2;
        }
    }

    public static class CourierDestinationData {
        public final String name;
        public final String world;
        public final double x;
        public final double y;
        public final double z;
        public final double radius;

        public CourierDestinationData(String name, String world, double x, double y, double z, double radius) {
            this.name = name;
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
            this.radius = radius;
        }
    }

    public static class CourierChestData {
        public final String name;
        public final String world;
        public final int x;
        public final int y;
        public final int z;

        public CourierChestData(String name, String world, int x, int y, int z) {
            this.name = name;
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    public static class CourierStationData {
        public final String name;
        public final String type;
        public final String world;
        public final double x;
        public final double y;
        public final double z;
        public final float yaw;

        public CourierStationData(String name, String type, String world, double x, double y, double z, float yaw) {
            this.name = name;
            this.type = type;
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
        }
    }

    public static class TiristDestinationData {
        public final String name;
        public final String world;
        public final double x;
        public final double y;
        public final double z;
        public final double radius;

        public TiristDestinationData(String name, String world, double x, double y, double z, double radius) {
            this.name = name;
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
            this.radius = radius;
        }
    }

    public static class TiristStationData {
        public final String name;
        public final String type;
        public final String world;
        public final double x;
        public final double y;
        public final double z;
        public final float yaw;

        public TiristStationData(String name, String type, String world, double x, double y, double z, float yaw) {
            this.name = name;
            this.type = type;
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
        }
    }

    public static class PizzaChefDestinationData {
        public final String name;
        public final String world;
        public final double x;
        public final double y;
        public final double z;
        public final double radius;

        public PizzaChefDestinationData(String name, String world, double x, double y, double z, double radius) {
            this.name = name;
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
            this.radius = radius;
        }
    }

    public static class PizzaChefStationData {
        public final String name;
        public final String type;
        public final String world;
        public final double x;
        public final double y;
        public final double z;
        public final float yaw;

        public PizzaChefStationData(String name, String type, String world, double x, double y, double z, float yaw) {
            this.name = name;
            this.type = type;
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
        }
    }

    public static class ElectricianDestinationData {
        public final String name;
        public final String world;
        public final double x;
        public final double y;
        public final double z;
        public final double radius;

        public ElectricianDestinationData(String name, String world, double x, double y, double z, double radius) {
            this.name = name;
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
            this.radius = radius;
        }
    }

    public static class ElectricianStationData {
        public final String name;
        public final String type;
        public final String world;
        public final double x;
        public final double y;
        public final double z;
        public final float yaw;

        public ElectricianStationData(String name, String type, String world, double x, double y, double z, float yaw) {
            this.name = name;
            this.type = type;
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
        }
    }

    public static class GunoierDestinationData {
        public final String name;
        public final String world;
        public final double x;
        public final double y;
        public final double z;
        public final double radius;

        public GunoierDestinationData(String name, String world, double x, double y, double z, double radius) {
            this.name = name;
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
            this.radius = radius;
        }
    }

    public static class GunoierStationData {
        public final String name;
        public final String type;
        public final String world;
        public final double x;
        public final double y;
        public final double z;
        public final float yaw;

        public GunoierStationData(String name, String type, String world, double x, double y, double z, float yaw) {
            this.name = name;
            this.type = type;
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
        }
    }

    public static class SudorDestinationData {
        public final String name;
        public final String world;
        public final double x;
        public final double y;
        public final double z;
        public final double radius;
        public final String minigame;

        public SudorDestinationData(String name, String world, double x, double y, double z, double radius) {
            this(name, world, x, y, z, radius, "random");
        }

        public SudorDestinationData(String name, String world, double x, double y, double z, double radius, String minigame) {
            this.name = name;
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
            this.radius = radius;
            this.minigame = minigame;
        }
    }

    public static class SudorStationData {
        public final String name;
        public final String type;
        public final String world;
        public final double x;
        public final double y;
        public final double z;
        public final float yaw;

        public SudorStationData(String name, String type, String world, double x, double y, double z, float yaw) {
            this.name = name;
            this.type = type;
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
        }
    }

    public static class PadurarZoneData {
        public final String name;
        public final String world;
        public final int x1;
        public final int y1;
        public final int z1;
        public final int x2;
        public final int y2;
        public final int z2;

        public PadurarZoneData(String name, String world, int x1, int y1, int z1, int x2, int y2, int z2) {
            this.name = name;
            this.world = world;
            this.x1 = x1;
            this.y1 = y1;
            this.z1 = z1;
            this.x2 = x2;
            this.y2 = y2;
            this.z2 = z2;
        }
    }

    public static class MinerZoneData {
        public final String name;
        public final String world;
        public final int x1;
        public final int y1;
        public final int z1;
        public final int x2;
        public final int y2;
        public final int z2;

        public MinerZoneData(String name, String world, int x1, int y1, int z1, int x2, int y2, int z2) {
            this.name = name;
            this.world = world;
            this.x1 = x1;
            this.y1 = y1;
            this.z1 = z1;
            this.x2 = x2;
            this.y2 = y2;
            this.z2 = z2;
        }
    }

    public static class PescarZoneData {
        public final String name;
        public final String world;
        public final int x1;
        public final int y1;
        public final int z1;
        public final int x2;
        public final int y2;
        public final int z2;

        public PescarZoneData(String name, String world, int x1, int y1, int z1, int x2, int y2, int z2) {
            this.name = name;
            this.world = world;
            this.x1 = x1;
            this.y1 = y1;
            this.z1 = z1;
            this.x2 = x2;
            this.y2 = y2;
            this.z2 = z2;
        }
    }

    public static class GraveLocationData {
        public final String name;
        public final String world;
        public final double x;
        public final double y;
        public final double z;

        public GraveLocationData(String name, String world, double x, double y, double z) {
            this.name = name;
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    public static class ConstructorZoneData {
        public final String name;
        public final String world;
        public final double x1;
        public final double y1;
        public final double z1;
        public final double x2;
        public final double y2;
        public final double z2;

        public ConstructorZoneData(String name, String world, double x1, double y1, double z1, double x2, double y2, double z2) {
            this.name = name;
            this.world = world;
            this.x1 = Math.min(x1, x2);
            this.y1 = Math.min(y1, y2);
            this.z1 = Math.min(z1, z2);
            this.x2 = Math.max(x1, x2);
            this.y2 = Math.max(y1, y2);
            this.z2 = Math.max(z1, z2);
        }

        public double getCenterX() {
            return (this.x1 + this.x2) / 2.0;
        }

        public double getCenterY() {
            return (this.y1 + this.y2) / 2.0;
        }

        public double getCenterZ() {
            return (this.z1 + this.z2) / 2.0;
        }

        /*
         * Enabled force condition propagation
         * Lifted jumps to return sites
         */
        public boolean contains(String worldName, BlockPos pos) {
            if (!this.world.equalsIgnoreCase(worldName)) {
                return false;
            }
            double px = (double)pos.getX() + 0.5;
            double py = (double)pos.getY() + 0.5;
            double pz = (double)pos.getZ() + 0.5;
            if (!(px >= this.x1)) return false;
            if (!(px <= this.x2 + 1.0)) return false;
            double d = this.y2 - this.y1 < 15.0 ? this.y1 - 15.0 : this.y1 - 4.0;
            if (!(py >= d)) return false;
            double d2 = this.y2 - this.y1 < 15.0 ? this.y2 + 60.0 : this.y2 + 15.0;
            if (!(py <= d2 + 1.0)) return false;
            if (!(pz >= this.z1)) return false;
            if (!(pz <= this.z2 + 1.0)) return false;
            return true;
        }

        /*
         * Enabled force condition propagation
         * Lifted jumps to return sites
         */
        public boolean contains(String worldName, double px, double py, double pz) {
            if (!this.world.equalsIgnoreCase(worldName)) {
                return false;
            }
            if (!(px >= this.x1)) return false;
            if (!(px <= this.x2 + 1.0)) return false;
            double d = this.y2 - this.y1 < 15.0 ? this.y1 - 15.0 : this.y1 - 4.0;
            if (!(py >= d)) return false;
            double d2 = this.y2 - this.y1 < 15.0 ? this.y2 + 60.0 : this.y2 + 15.0;
            if (!(py <= d2 + 1.0)) return false;
            if (!(pz >= this.z1)) return false;
            if (!(pz <= this.z2 + 1.0)) return false;
            return true;
        }

        public double getDistance(String worldName, BlockPos pos) {
            if (!this.world.equalsIgnoreCase(worldName)) {
                return Double.MAX_VALUE;
            }
            double cx = this.getCenterX();
            double cy = this.getCenterY();
            double cz = this.getCenterZ();
            double dx = (double)pos.getX() + 0.5 - cx;
            double dy = (double)pos.getY() + 0.5 - cy;
            double dz = (double)pos.getZ() + 0.5 - cz;
            return Math.sqrt(dx * dx + dy * dy + dz * dz);
        }
    }

    public static class ConstructorProgress {
        public final int level;
        public final int xp;
        public final double unpaidMoney;
        public final int unpaidXp;
        public final double totalMoney;
        public final int unpaidTasks;
        public final int totalTasks;

        public ConstructorProgress(int level, int xp, double unpaidMoney, int unpaidXp, double totalMoney, int unpaidTasks, int totalTasks) {
            this.level = level;
            this.xp = xp;
            this.unpaidMoney = unpaidMoney;
            this.unpaidXp = unpaidXp;
            this.totalMoney = totalMoney;
            this.unpaidTasks = unpaidTasks;
            this.totalTasks = totalTasks;
        }
    }

    public static class PescarDropData {
        public final String zoneName;
        public final String itemId;
        public final int weight;
        public final int minQty;
        public final int maxQty;

        public PescarDropData(String zoneName, String itemId, int weight, int minQty, int maxQty) {
            this.zoneName = zoneName;
            this.itemId = itemId;
            this.weight = weight;
            this.minQty = minQty;
            this.maxQty = maxQty;
        }

        public PescarDropData(String itemId, int weight, int minQty, int maxQty) {
            this.zoneName = "";
            this.itemId = itemId;
            this.weight = weight;
            this.minQty = minQty;
            this.maxQty = maxQty;
        }
    }

    public static class PescarProgress {
        public final int level;
        public final int xp;
        public final int unpaidFish;
        public final double unpaidMoney;
        public final int unpaidXp;
        public final double totalMoney;

        public PescarProgress(int level, int xp, int unpaidFish, double unpaidMoney, int unpaidXp, double totalMoney) {
            this.level = level;
            this.xp = xp;
            this.unpaidFish = unpaidFish;
            this.unpaidMoney = unpaidMoney;
            this.unpaidXp = unpaidXp;
            this.totalMoney = totalMoney;
        }
    }

    public static class MinerProgress {
        public final int level;
        public final int xp;
        public final int unpaidOres;
        public final int unpaidLogs;
        public final double unpaidMoney;
        public final int unpaidXp;
        public final double totalMoney;

        public MinerProgress(int level, int xp, int unpaidOres, double unpaidMoney, int unpaidXp, double totalMoney) {
            this.level = level;
            this.xp = xp;
            this.unpaidOres = unpaidOres;
            this.unpaidLogs = unpaidOres;
            this.unpaidMoney = unpaidMoney;
            this.unpaidXp = unpaidXp;
            this.totalMoney = totalMoney;
        }
    }

    public static class PadurarProgress {
        public final int level;
        public final int xp;
        public final int unpaidLogs;
        public final double unpaidMoney;
        public final int unpaidXp;
        public final double totalMoney;

        public PadurarProgress(int level, int xp, int unpaidLogs, double unpaidMoney, int unpaidXp, double totalMoney) {
            this.level = level;
            this.xp = xp;
            this.unpaidLogs = unpaidLogs;
            this.unpaidMoney = unpaidMoney;
            this.unpaidXp = unpaidXp;
            this.totalMoney = totalMoney;
        }
    }

    public static class SudorProgress {
        public final int level;
        public final int xp;
        public final int deliveredJobs;
        public final double unpaidMoney;
        public final int unpaidXp;
        public final double totalMoney;
        public final int unpaidDelivered;

        public SudorProgress(int level, int xp, int deliveredJobs, double unpaidMoney, int unpaidXp, double totalMoney, int unpaidDelivered) {
            this.level = level;
            this.xp = xp;
            this.deliveredJobs = deliveredJobs;
            this.unpaidMoney = unpaidMoney;
            this.unpaidXp = unpaidXp;
            this.totalMoney = totalMoney;
            this.unpaidDelivered = unpaidDelivered;
        }
    }

    public static class GunoierProgress {
        public final int level;
        public final int xp;
        public final int deliveredBags;
        public final double unpaidMoney;
        public final int unpaidXp;
        public final double totalMoney;
        public final int unpaidDelivered;
        public final int unpaidNightDelivered;

        public GunoierProgress(int level, int xp, int deliveredBags, double unpaidMoney, int unpaidXp, double totalMoney, int unpaidDelivered, int unpaidNightDelivered) {
            this.level = level;
            this.xp = xp;
            this.deliveredBags = deliveredBags;
            this.unpaidMoney = unpaidMoney;
            this.unpaidXp = unpaidXp;
            this.totalMoney = totalMoney;
            this.unpaidDelivered = unpaidDelivered;
            this.unpaidNightDelivered = unpaidNightDelivered;
        }
    }

    public static class ElectricianProgress {
        public final int level;
        public final int xp;
        public final int deliveredJobs;
        public final double unpaidMoney;
        public final int unpaidXp;
        public final double totalMoney;
        public final int unpaidDelivered;

        public ElectricianProgress(int level, int xp, int deliveredJobs, double unpaidMoney, int unpaidXp, double totalMoney, int unpaidDelivered) {
            this.level = level;
            this.xp = xp;
            this.deliveredJobs = deliveredJobs;
            this.unpaidMoney = unpaidMoney;
            this.unpaidXp = unpaidXp;
            this.totalMoney = totalMoney;
            this.unpaidDelivered = unpaidDelivered;
        }
    }

    public static class PizzaChefProgress {
        public final int level;
        public final int xp;
        public final int deliveredPizzas;
        public final double unpaidMoney;
        public final int unpaidXp;
        public final double totalMoney;
        public final int unpaidDelivered;
        public final int stockDough;
        public final int stockSauce;
        public final int stockCheese;
        public final int stockToppings;
        public final int upgradeEngine;
        public final int upgradeThermal;
        public final int upgradeNeon;

        public PizzaChefProgress(int level, int xp, int deliveredPizzas, double unpaidMoney, int unpaidXp, double totalMoney, int unpaidDelivered, int stockDough, int stockSauce, int stockCheese, int stockToppings, int upgradeEngine, int upgradeThermal, int upgradeNeon) {
            this.level = level;
            this.xp = xp;
            this.deliveredPizzas = deliveredPizzas;
            this.unpaidMoney = unpaidMoney;
            this.unpaidXp = unpaidXp;
            this.totalMoney = totalMoney;
            this.unpaidDelivered = unpaidDelivered;
            this.stockDough = stockDough;
            this.stockSauce = stockSauce;
            this.stockCheese = stockCheese;
            this.stockToppings = stockToppings;
            this.upgradeEngine = upgradeEngine;
            this.upgradeThermal = upgradeThermal;
            this.upgradeNeon = upgradeNeon;
        }
    }

    public static class TiristProgress {
        public final int level;
        public final int xp;
        public final int deliveredContainers;
        public final double unpaidMoney;
        public final int unpaidXp;
        public final double totalMoney;
        public final int unpaidDelivered;

        public TiristProgress(int level, int xp, int deliveredContainers, double unpaidMoney, int unpaidXp, double totalMoney, int unpaidDelivered) {
            this.level = level;
            this.xp = xp;
            this.deliveredContainers = deliveredContainers;
            this.unpaidMoney = unpaidMoney;
            this.unpaidXp = unpaidXp;
            this.totalMoney = totalMoney;
            this.unpaidDelivered = unpaidDelivered;
        }
    }

    public static class CourierProgress {
        public final int level;
        public final int xp;
        public final int deliveredPackages;
        public final double unpaidMoney;
        public final int unpaidXp;
        public final double totalMoney;
        public final int unpaidDelivered;

        public CourierProgress(int level, int xp, int deliveredPackages, double unpaidMoney, int unpaidXp, double totalMoney, int unpaidDelivered) {
            this.level = level;
            this.xp = xp;
            this.deliveredPackages = deliveredPackages;
            this.unpaidMoney = unpaidMoney;
            this.unpaidXp = unpaidXp;
            this.totalMoney = totalMoney;
            this.unpaidDelivered = unpaidDelivered;
        }
    }

    public static class CocaProgress {
        public final int level;
        public final int xp;

        public CocaProgress(int level, int xp) {
            this.level = level;
            this.xp = xp;
        }
    }

    public static class FarmerProgress {
        public final int level;
        public final int xp;
        public final int unpaidPlanted;
        public final int unpaidFertilized;
        public final int unpaidHarvested;
        public final double unpaidMoney;
        public final int unpaidXp;

        public FarmerProgress(int level, int xp, int unpaidPlanted, int unpaidFertilized, int unpaidHarvested, double unpaidMoney, int unpaidXp) {
            this.level = level;
            this.xp = xp;
            this.unpaidPlanted = unpaidPlanted;
            this.unpaidFertilized = unpaidFertilized;
            this.unpaidHarvested = unpaidHarvested;
            this.unpaidMoney = unpaidMoney;
            this.unpaidXp = unpaidXp;
        }
    }
}
