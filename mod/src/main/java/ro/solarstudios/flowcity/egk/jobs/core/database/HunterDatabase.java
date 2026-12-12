package ro.solarstudios.flowcity.egk.jobs.core.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import ro.solarstudios.flowcity.egk.core.db.DatabaseManager;
import ro.solarstudios.flowcity.egk.core.db.SQLDialectHelper;
import ro.solarstudios.flowcity.egk.jobs.EJobs;

public class HunterDatabase {
    public static void initTables(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement();){
            stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_hunter_progress (uuid VARCHAR(36) PRIMARY KEY,level INTEGER DEFAULT 1,xp INTEGER DEFAULT 0,animals_hunted INTEGER DEFAULT 0,perfect_cuts INTEGER DEFAULT 0,unpaid_money DOUBLE DEFAULT 0.0,unpaid_xp INTEGER DEFAULT 0,total_money DOUBLE DEFAULT 0.0);");
            stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_hunter_zones (name VARCHAR(64) PRIMARY KEY,dimension VARCHAR(64) NOT NULL,min_x INTEGER NOT NULL,min_y INTEGER NOT NULL,min_z INTEGER NOT NULL,max_x INTEGER NOT NULL,max_y INTEGER NOT NULL,max_z INTEGER NOT NULL,max_animals INTEGER DEFAULT 12,spawn_interval INTEGER DEFAULT 15,allowed_animals TEXT);");
            stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_hunter_drops (wildlife_id VARCHAR(32) PRIMARY KEY,base_meat INTEGER DEFAULT 3,base_pelt INTEGER DEFAULT 1,trophy_item VARCHAR(64),trophy_chance DOUBLE DEFAULT 0.5,trophy_nbt TEXT DEFAULT '');");
            try {
                stmt.execute("ALTER TABLE ejobs_hunter_drops ADD COLUMN trophy_nbt TEXT DEFAULT ''");
            }
            catch (SQLException sQLException) {
                // empty catch block
            }
            try {
                stmt.execute("ALTER TABLE ejobs_hunter_drops ADD COLUMN xp_reward INTEGER DEFAULT 0");
            }
            catch (SQLException sQLException) {
                // empty catch block
            }
            stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_hunter_weapons (level INTEGER PRIMARY KEY,gun_id VARCHAR(64) NOT NULL,ammo_id VARCHAR(64) NOT NULL,ammo_count INTEGER DEFAULT 30,xp_required INTEGER DEFAULT 100,bonus_money DOUBLE DEFAULT 0.0,knife_id VARCHAR(64) DEFAULT 'hunterjob:hunting_knife');");
            try {
                stmt.execute("ALTER TABLE ejobs_hunter_weapons ADD COLUMN knife_id VARCHAR(64) DEFAULT 'hunterjob:hunting_knife'");
            }
            catch (SQLException sQLException) {
                // empty catch block
            }
            try {
                stmt.execute("ALTER TABLE ejobs_hunter_weapons ADD COLUMN animal_rewards TEXT DEFAULT ''");
            }
            catch (SQLException sQLException) {
                // empty catch block
            }
            try {
                stmt.execute("ALTER TABLE ejobs_hunter_weapons ADD COLUMN animal_xp_rewards TEXT DEFAULT ''");
            }
            catch (SQLException sQLException) {
                // empty catch block
            }
            stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_hunter_armed_players (player_uuid VARCHAR(36) PRIMARY KEY,gun_id VARCHAR(64) NOT NULL,given_time BIGINT NOT NULL);");
            stmt.execute("CREATE TABLE IF NOT EXISTS ejobs_hunter_animals (uuid VARCHAR(36) PRIMARY KEY,zone_name VARCHAR(64) NOT NULL,spawn_time BIGINT NOT NULL);");
            try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM ejobs_hunter_drops");){
                if (rs.next() && rs.getInt(1) == 0) {
                    stmt.execute("INSERT INTO ejobs_hunter_drops VALUES ('bear', 6, 1, 'hunterjob:bear_claws', 0.8, '')");
                    stmt.execute("INSERT INTO ejobs_hunter_drops VALUES ('boar_tusked', 4, 1, 'hunterjob:boar_tusks', 0.65, '')");
                    stmt.execute("INSERT INTO ejobs_hunter_drops VALUES ('boar_tuskless', 3, 1, '', 0.0, '')");
                    stmt.execute("INSERT INTO ejobs_hunter_drops VALUES ('deer', 3, 1, '', 0.0, '')");
                    stmt.execute("INSERT INTO ejobs_hunter_drops VALUES ('stag', 5, 1, 'hunterjob:deer_antlers', 0.7, '')");
                    stmt.execute("INSERT INTO ejobs_hunter_drops VALUES ('alpha_stag', 8, 2, 'hunterjob:alpha_antlers', 1.0, '')");
                    stmt.execute("INSERT INTO ejobs_hunter_drops VALUES ('rabbit', 2, 1, 'minecraft:rabbit_foot', 0.4, '')");
                }
            }
            ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM ejobs_hunter_weapons");
            try {
                if (rs.next() && rs.getInt(1) == 0) {
                    stmt.execute("INSERT INTO ejobs_hunter_weapons VALUES (1, 'tacz:ai_awp', 'tacz:338', 30, 200, 0.0, 'hunterjob:hunting_knife')");
                    stmt.execute("INSERT INTO ejobs_hunter_weapons VALUES (2, 'tacz:ai_awp', 'tacz:338', 40, 500, 200.0, 'hunterjob:hunting_knife')");
                    stmt.execute("INSERT INTO ejobs_hunter_weapons VALUES (3, 'tacz:ai_awp', 'tacz:338', 50, 1000, 500.0, 'hunterjob:hunting_knife')");
                    stmt.execute("INSERT INTO ejobs_hunter_weapons VALUES (4, 'tacz:ai_awp', 'tacz:338', 60, 2000, 900.0, 'hunterjob:hunting_knife')");
                    stmt.execute("INSERT INTO ejobs_hunter_weapons VALUES (5, 'tacz:ai_awp', 'tacz:338', 75, 3500, 1500.0, 'hunterjob:hunting_knife')");
                    stmt.execute("INSERT INTO ejobs_hunter_weapons VALUES (6, 'tacz:ai_awp', 'tacz:338', 90, 5500, 2200.0, 'hunterjob:hunting_knife')");
                    stmt.execute("INSERT INTO ejobs_hunter_weapons VALUES (7, 'tacz:ai_awp', 'tacz:338', 105, 8000, 3000.0, 'hunterjob:hunting_knife')");
                    stmt.execute("INSERT INTO ejobs_hunter_weapons VALUES (8, 'tacz:ai_awp', 'tacz:338', 120, 11000, 4000.0, 'hunterjob:hunting_knife')");
                    stmt.execute("INSERT INTO ejobs_hunter_weapons VALUES (9, 'tacz:ai_awp', 'tacz:338', 140, 15000, 5200.0, 'hunterjob:hunting_knife')");
                    stmt.execute("INSERT INTO ejobs_hunter_weapons VALUES (10, 'tacz:ai_awp', 'tacz:338', 160, 20000, 6500.0, 'hunterjob:hunting_knife')");
                } else {
                    for (int lvl = 6; lvl <= 10; ++lvl) {
                        int ammo = 75 + (lvl - 5) * 15;
                        int xp = 3500 + (lvl - 5) * 2500;
                        double bonus = 1500.0 + (double)(lvl - 5) * 800.0;
                        stmt.execute("INSERT OR IGNORE INTO ejobs_hunter_weapons (level, gun_id, ammo_id, ammo_count, xp_required, bonus_money, knife_id) VALUES (" + lvl + ", 'tacz:ai_awp', 'tacz:338', " + ammo + ", " + xp + ", " + bonus + ", 'hunterjob:hunting_knife')");
                    }
                }
            }
            finally {
                if (rs != null) {
                    rs.close();
                }
            }
        }
    }

    public static CompletableFuture<HunterProgress> getHunterProgress(UUID uuid) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "SELECT level, xp, animals_hunted, perfect_cuts, unpaid_money, unpaid_xp, total_money FROM ejobs_hunter_progress WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                try (ResultSet rs = pstmt.executeQuery();){
                    if (!rs.next()) return new HunterProgress(1, 0, 0, 0, 0.0, 0, 0.0);
                    HunterProgress hunterProgress = new HunterProgress(rs.getInt("level"), rs.getInt("xp"), rs.getInt("animals_hunted"), rs.getInt("perfect_cuts"), rs.getDouble("unpaid_money"), rs.getInt("unpaid_xp"), rs.getDouble("total_money"));
                    return hunterProgress;
                }
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to fetch hunter progress for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
        });
    }

    public static CompletableFuture<Void> saveHunterProgress(UUID uuid, int level, int xp, int animalsHunted, int perfectCuts, double unpaidMoney, int unpaidXp, double totalMoney) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = SQLDialectHelper.format("INSERT INTO ejobs_hunter_progress (uuid, level, xp, animals_hunted, perfect_cuts, unpaid_money, unpaid_xp, total_money) VALUES (?, ?, ?, ?, ?, ?, ?, ?) ON CONFLICT(uuid) DO UPDATE SET level = ?, xp = ?, animals_hunted = ?, perfect_cuts = ?, unpaid_money = ?, unpaid_xp = ?, total_money = ?");
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                pstmt.setInt(2, level);
                pstmt.setInt(3, xp);
                pstmt.setInt(4, animalsHunted);
                pstmt.setInt(5, perfectCuts);
                pstmt.setDouble(6, unpaidMoney);
                pstmt.setInt(7, unpaidXp);
                pstmt.setDouble(8, totalMoney);
                pstmt.setInt(9, level);
                pstmt.setInt(10, xp);
                pstmt.setInt(11, animalsHunted);
                pstmt.setInt(12, perfectCuts);
                pstmt.setDouble(13, unpaidMoney);
                pstmt.setInt(14, unpaidXp);
                pstmt.setDouble(15, totalMoney);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to save hunter progress for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Integer> claimHunterPayout(UUID uuid, double claimedMoney, int claimedXp) {
        return DatabaseManager.queryAsync(conn -> {
            Integer n;
            block8: {
                String sql = "UPDATE ejobs_hunter_progress SET unpaid_money = 0.0, unpaid_xp = 0 WHERE uuid = ? AND (unpaid_money > 0 OR unpaid_xp > 0)";
                PreparedStatement pstmt = conn.prepareStatement(sql);
                try {
                    pstmt.setString(1, uuid.toString());
                    n = pstmt.executeUpdate();
                    if (pstmt == null) break block8;
                }
                catch (Throwable throwable) {
                    try {
                        if (pstmt != null) {
                            try {
                                pstmt.close();
                            }
                            catch (Throwable throwable2) {
                                throwable.addSuppressed(throwable2);
                            }
                        }
                        throw throwable;
                    }
                    catch (SQLException e) {
                        EJobs.LOGGER.error("Failed to claim hunter payout for " + String.valueOf(uuid), (Throwable)e);
                        throw new RuntimeException("Database error occurred", e);
                    }
                }
                pstmt.close();
            }
            return n;
        });
    }

    public static CompletableFuture<HunterProgress> addHarvestRewards(UUID uuid, int earnedXp, double earnedMoney, boolean isPerfect) {
        return DatabaseManager.queryAsync(conn -> {
            int perfectInc = isPerfect ? 1 : 0;
            String sql = SQLDialectHelper.format("INSERT INTO ejobs_hunter_progress (uuid, level, xp, animals_hunted, perfect_cuts, unpaid_money, unpaid_xp, total_money) VALUES (?, 1, ?, 1, ?, ?, ?, ?) ON CONFLICT(uuid) DO UPDATE SET xp = xp + ?, animals_hunted = animals_hunted + 1, perfect_cuts = perfect_cuts + ?, unpaid_money = unpaid_money + ?, unpaid_xp = unpaid_xp + ?, total_money = total_money + ?");
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                pstmt.setInt(2, earnedXp);
                pstmt.setInt(3, perfectInc);
                pstmt.setDouble(4, earnedMoney);
                pstmt.setInt(5, earnedXp);
                pstmt.setDouble(6, earnedMoney);
                pstmt.setInt(7, earnedXp);
                pstmt.setInt(8, perfectInc);
                pstmt.setDouble(9, earnedMoney);
                pstmt.setInt(10, earnedXp);
                pstmt.setDouble(11, earnedMoney);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to add harvest rewards for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        }).thenCompose(v -> HunterDatabase.getHunterProgress(uuid));
    }

    public static CompletableFuture<List<HunterZoneData>> getAllZones() {
        return DatabaseManager.queryAsync(conn -> {
            ArrayList<HunterZoneData> zones = new ArrayList<HunterZoneData>();
            String sql = "SELECT name, dimension, min_x, min_y, min_z, max_x, max_y, max_z, max_animals, spawn_interval, allowed_animals FROM ejobs_hunter_zones";
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(sql);){
                while (rs.next()) {
                    zones.add(new HunterZoneData(rs.getString("name"), rs.getString("dimension"), rs.getInt("min_x"), rs.getInt("min_y"), rs.getInt("min_z"), rs.getInt("max_x"), rs.getInt("max_y"), rs.getInt("max_z"), rs.getInt("max_animals"), rs.getInt("spawn_interval"), rs.getString("allowed_animals")));
                }
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to fetch hunter zones", (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return zones;
        });
    }

    public static CompletableFuture<Void> saveZone(HunterZoneData zone) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = SQLDialectHelper.format("INSERT INTO ejobs_hunter_zones (name, dimension, min_x, min_y, min_z, max_x, max_y, max_z, max_animals, spawn_interval, allowed_animals) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) ON CONFLICT(name) DO UPDATE SET dimension = ?, min_x = ?, min_y = ?, min_z = ?, max_x = ?, max_y = ?, max_z = ?, max_animals = ?, spawn_interval = ?, allowed_animals = ?");
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, zone.name);
                pstmt.setString(2, zone.dimension);
                pstmt.setInt(3, zone.minX);
                pstmt.setInt(4, zone.minY);
                pstmt.setInt(5, zone.minZ);
                pstmt.setInt(6, zone.maxX);
                pstmt.setInt(7, zone.maxY);
                pstmt.setInt(8, zone.maxZ);
                pstmt.setInt(9, zone.maxAnimals);
                pstmt.setInt(10, zone.spawnInterval);
                pstmt.setString(11, zone.allowedAnimals);
                pstmt.setString(12, zone.dimension);
                pstmt.setInt(13, zone.minX);
                pstmt.setInt(14, zone.minY);
                pstmt.setInt(15, zone.minZ);
                pstmt.setInt(16, zone.maxX);
                pstmt.setInt(17, zone.maxY);
                pstmt.setInt(18, zone.maxZ);
                pstmt.setInt(19, zone.maxAnimals);
                pstmt.setInt(20, zone.spawnInterval);
                pstmt.setString(21, zone.allowedAnimals);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to save hunter zone " + zone.name, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> deleteZone(String name) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "DELETE FROM ejobs_hunter_zones WHERE name = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, name);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to delete hunter zone " + name, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<List<HunterDropData>> getAllDrops() {
        return DatabaseManager.queryAsync(conn -> {
            ArrayList<HunterDropData> drops = new ArrayList<HunterDropData>();
            String sql = "SELECT wildlife_id, base_meat, base_pelt, trophy_item, trophy_chance, trophy_nbt, xp_reward FROM ejobs_hunter_drops";
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(sql);){
                while (rs.next()) {
                    String trophyNbt = "";
                    try {
                        trophyNbt = rs.getString("trophy_nbt");
                        if (trophyNbt == null) {
                            trophyNbt = "";
                        }
                    }
                    catch (Exception exception) {
                        // empty catch block
                    }
                    int xpReward = 0;
                    try {
                        xpReward = rs.getInt("xp_reward");
                    }
                    catch (Exception exception) {
                        // empty catch block
                    }
                    drops.add(new HunterDropData(rs.getString("wildlife_id"), rs.getInt("base_meat"), rs.getInt("base_pelt"), rs.getString("trophy_item"), rs.getDouble("trophy_chance"), trophyNbt, xpReward));
                }
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to fetch hunter drops", (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return drops;
        });
    }

    public static CompletableFuture<Void> saveDrop(HunterDropData drop) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = SQLDialectHelper.format("INSERT INTO ejobs_hunter_drops (wildlife_id, base_meat, base_pelt, trophy_item, trophy_chance, trophy_nbt, xp_reward) VALUES (?, ?, ?, ?, ?, ?, ?) ON CONFLICT(wildlife_id) DO UPDATE SET base_meat = ?, base_pelt = ?, trophy_item = ?, trophy_chance = ?, trophy_nbt = ?, xp_reward = ?");
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, drop.wildlifeId);
                pstmt.setInt(2, drop.baseMeat);
                pstmt.setInt(3, drop.basePelt);
                pstmt.setString(4, drop.trophyItem != null ? drop.trophyItem : "");
                pstmt.setDouble(5, drop.trophyChance);
                pstmt.setString(6, drop.trophyNbt != null ? drop.trophyNbt : "");
                pstmt.setInt(7, drop.xpReward);
                pstmt.setInt(8, drop.baseMeat);
                pstmt.setInt(9, drop.basePelt);
                pstmt.setString(10, drop.trophyItem != null ? drop.trophyItem : "");
                pstmt.setDouble(11, drop.trophyChance);
                pstmt.setString(12, drop.trophyNbt != null ? drop.trophyNbt : "");
                pstmt.setInt(13, drop.xpReward);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to save hunter drop for " + drop.wildlifeId, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<List<HunterLevelWeaponData>> getAllLevelWeapons() {
        return DatabaseManager.queryAsync(conn -> {
            ArrayList<HunterLevelWeaponData> weapons = new ArrayList<HunterLevelWeaponData>();
            String sql = "SELECT level, gun_id, ammo_id, ammo_count, xp_required, bonus_money, knife_id, animal_rewards, animal_xp_rewards FROM ejobs_hunter_weapons ORDER BY level ASC";
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(sql);){
                while (rs.next()) {
                    String knifeId = "hunterjob:hunting_knife";
                    try {
                        String val = rs.getString("knife_id");
                        if (val != null && !val.trim().isEmpty()) {
                            knifeId = val;
                        }
                    }
                    catch (Exception val) {
                        // empty catch block
                    }
                    String animalRewards = "";
                    try {
                        String val = rs.getString("animal_rewards");
                        if (val != null) {
                            animalRewards = val;
                        }
                    }
                    catch (Exception val) {
                        // empty catch block
                    }
                    String animalXpRewards = "";
                    try {
                        String val = rs.getString("animal_xp_rewards");
                        if (val != null) {
                            animalXpRewards = val;
                        }
                    }
                    catch (Exception exception) {
                        // empty catch block
                    }
                    weapons.add(new HunterLevelWeaponData(rs.getInt("level"), rs.getString("gun_id"), rs.getString("ammo_id"), rs.getInt("ammo_count"), rs.getInt("xp_required"), rs.getDouble("bonus_money"), knifeId, animalRewards, animalXpRewards));
                }
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to fetch hunter weapons", (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return weapons;
        });
    }

    public static CompletableFuture<Void> saveLevelWeapon(HunterLevelWeaponData data) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = SQLDialectHelper.format("INSERT INTO ejobs_hunter_weapons (level, gun_id, ammo_id, ammo_count, xp_required, bonus_money, knife_id, animal_rewards, animal_xp_rewards) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) ON CONFLICT(level) DO UPDATE SET gun_id = ?, ammo_id = ?, ammo_count = ?, xp_required = ?, bonus_money = ?, knife_id = ?, animal_rewards = ?, animal_xp_rewards = ?");
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setInt(1, data.level);
                pstmt.setString(2, data.gunId);
                pstmt.setString(3, data.ammoId);
                pstmt.setInt(4, data.ammoCount);
                pstmt.setInt(5, data.xpRequired);
                pstmt.setDouble(6, data.bonusMoney);
                pstmt.setString(7, data.knifeId != null ? data.knifeId : "hunterjob:hunting_knife");
                pstmt.setString(8, data.animalRewards != null ? data.animalRewards : "");
                pstmt.setString(9, data.animalXpRewards != null ? data.animalXpRewards : "");
                pstmt.setString(10, data.gunId);
                pstmt.setString(11, data.ammoId);
                pstmt.setInt(12, data.ammoCount);
                pstmt.setInt(13, data.xpRequired);
                pstmt.setDouble(14, data.bonusMoney);
                pstmt.setString(15, data.knifeId != null ? data.knifeId : "hunterjob:hunting_knife");
                pstmt.setString(16, data.animalRewards != null ? data.animalRewards : "");
                pstmt.setString(17, data.animalXpRewards != null ? data.animalXpRewards : "");
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to save hunter weapon for level " + data.level, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> addArmedPlayer(UUID uuid, String gunId) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = SQLDialectHelper.format("INSERT INTO ejobs_hunter_armed_players (player_uuid, gun_id, given_time) VALUES (?, ?, ?) ON CONFLICT(player_uuid) DO UPDATE SET gun_id = ?, given_time = ?");
            long now = System.currentTimeMillis();
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                pstmt.setString(2, gunId);
                pstmt.setLong(3, now);
                pstmt.setString(4, gunId);
                pstmt.setLong(5, now);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to register armed player " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> removeArmedPlayer(UUID uuid) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "DELETE FROM ejobs_hunter_armed_players WHERE player_uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to remove armed player " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Boolean> isArmedPlayer(UUID uuid) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "SELECT 1 FROM ejobs_hunter_armed_players WHERE player_uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                Boolean bl;
                block14: {
                    pstmt.setString(1, uuid.toString());
                    ResultSet rs = pstmt.executeQuery();
                    try {
                        bl = rs.next();
                        if (rs == null) break block14;
                    }
                    catch (Throwable throwable) {
                        if (rs != null) {
                            try {
                                rs.close();
                            }
                            catch (Throwable throwable2) {
                                throwable.addSuppressed(throwable2);
                            }
                        }
                        throw throwable;
                    }
                    rs.close();
                }
                return bl;
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to check armed player " + String.valueOf(uuid), (Throwable)e);
                return false;
            }
        });
    }

    public static CompletableFuture<List<UUID>> getAllArmedPlayers() {
        return DatabaseManager.queryAsync(conn -> {
            ArrayList<UUID> list = new ArrayList<UUID>();
            String sql = "SELECT player_uuid FROM ejobs_hunter_armed_players";
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(sql);){
                while (rs.next()) {
                    try {
                        list.add(UUID.fromString(rs.getString("player_uuid")));
                    }
                    catch (Exception exception) {}
                }
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to load armed players", (Throwable)e);
            }
            return list;
        });
    }

    public static CompletableFuture<Void> registerZoneAnimal(UUID uuid, String zoneName) {
        if (uuid == null || zoneName == null || zoneName.trim().isEmpty()) {
            return CompletableFuture.completedFuture(null);
        }
        return DatabaseManager.queryAsync(conn -> {
            String sql = "INSERT INTO ejobs_hunter_animals (uuid, zone_name, spawn_time) VALUES (?, ?, ?) ON CONFLICT(uuid) DO UPDATE SET zone_name = ?, spawn_time = ?";
            long now = System.currentTimeMillis();
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                pstmt.setString(2, zoneName.trim());
                pstmt.setLong(3, now);
                pstmt.setString(4, zoneName.trim());
                pstmt.setLong(5, now);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to register zone animal " + String.valueOf(uuid) + " in zone " + zoneName, (Throwable)e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> unregisterZoneAnimal(UUID uuid) {
        if (uuid == null) {
            return CompletableFuture.completedFuture(null);
        }
        return DatabaseManager.queryAsync(conn -> {
            String sql = "DELETE FROM ejobs_hunter_animals WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to unregister zone animal " + String.valueOf(uuid), (Throwable)e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> clearZoneAnimals(String zoneName) {
        if (zoneName == null || zoneName.trim().isEmpty()) {
            return CompletableFuture.completedFuture(null);
        }
        return DatabaseManager.queryAsync(conn -> {
            String sql = "DELETE FROM ejobs_hunter_animals WHERE LOWER(zone_name) = LOWER(?)";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, zoneName.trim());
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to clear zone animals for " + zoneName, (Throwable)e);
            }
            return null;
        });
    }

    public static CompletableFuture<Map<String, Set<UUID>>> getAllZoneAnimals() {
        return DatabaseManager.queryAsync(conn -> {
            ConcurrentHashMap<String, Set<UUID>> map = new ConcurrentHashMap<String, Set<UUID>>();
            String sql = "SELECT uuid, zone_name FROM ejobs_hunter_animals";
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(sql);){
                while (rs.next()) {
                    try {
                        String zName = rs.getString("zone_name");
                        UUID u = UUID.fromString(rs.getString("uuid"));
                        if (zName == null || zName.trim().isEmpty()) continue;
                        map.computeIfAbsent(zName.trim().toLowerCase(Locale.ROOT), k -> ConcurrentHashMap.newKeySet()).add(u);
                    }
                    catch (Exception exception) {}
                }
                return map;
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to load zone animals from database", (Throwable)e);
            }
            return map;
        });
    }

    public static class HunterZoneData {
        public final String name;
        public final String dimension;
        public final int minX;
        public final int minY;
        public final int minZ;
        public final int maxX;
        public final int maxY;
        public final int maxZ;
        public int maxAnimals;
        public int spawnInterval;
        public String allowedAnimals;

        public HunterZoneData(String name, String dimension, int minX, int minY, int minZ, int maxX, int maxY, int maxZ, int maxAnimals, int spawnInterval, String allowedAnimals) {
            this.name = name;
            this.dimension = dimension;
            this.minX = minX;
            this.minY = minY;
            this.minZ = minZ;
            this.maxX = maxX;
            this.maxY = maxY;
            this.maxZ = maxZ;
            this.maxAnimals = maxAnimals;
            this.spawnInterval = spawnInterval;
            this.allowedAnimals = allowedAnimals;
        }
    }

    public static class HunterDropData {
        public final String wildlifeId;
        public int baseMeat;
        public int basePelt;
        public String trophyItem;
        public double trophyChance;
        public String trophyNbt;
        public int xpReward;

        public HunterDropData(String wildlifeId, int baseMeat, int basePelt, String trophyItem, double trophyChance) {
            this(wildlifeId, baseMeat, basePelt, trophyItem, trophyChance, "", 0);
        }

        public HunterDropData(String wildlifeId, int baseMeat, int basePelt, String trophyItem, double trophyChance, String trophyNbt) {
            this(wildlifeId, baseMeat, basePelt, trophyItem, trophyChance, trophyNbt, 0);
        }

        public HunterDropData(String wildlifeId, int baseMeat, int basePelt, String trophyItem, double trophyChance, String trophyNbt, int xpReward) {
            this.wildlifeId = wildlifeId;
            this.baseMeat = baseMeat;
            this.basePelt = basePelt;
            this.trophyItem = trophyItem;
            this.trophyChance = trophyChance;
            this.trophyNbt = trophyNbt != null ? trophyNbt : "";
            this.xpReward = xpReward;
        }
    }

    public static class HunterLevelWeaponData {
        public final int level;
        public String gunId;
        public String ammoId;
        public int ammoCount;
        public int xpRequired;
        public double bonusMoney;
        public String knifeId;
        public String animalRewards;
        public String animalXpRewards;

        public HunterLevelWeaponData(int level, String gunId, String ammoId, int ammoCount, int xpRequired, double bonusMoney) {
            this(level, gunId, ammoId, ammoCount, xpRequired, bonusMoney, "hunterjob:hunting_knife", "", "");
        }

        public HunterLevelWeaponData(int level, String gunId, String ammoId, int ammoCount, int xpRequired, double bonusMoney, String knifeId) {
            this(level, gunId, ammoId, ammoCount, xpRequired, bonusMoney, knifeId, "", "");
        }

        public HunterLevelWeaponData(int level, String gunId, String ammoId, int ammoCount, int xpRequired, double bonusMoney, String knifeId, String animalRewards) {
            this(level, gunId, ammoId, ammoCount, xpRequired, bonusMoney, knifeId, animalRewards, "");
        }

        public HunterLevelWeaponData(int level, String gunId, String ammoId, int ammoCount, int xpRequired, double bonusMoney, String knifeId, String animalRewards, String animalXpRewards) {
            this.level = level;
            this.gunId = gunId;
            this.ammoId = ammoId;
            this.ammoCount = ammoCount;
            this.xpRequired = xpRequired;
            this.bonusMoney = bonusMoney;
            this.knifeId = knifeId != null && !knifeId.trim().isEmpty() ? knifeId : "hunterjob:hunting_knife";
            this.animalRewards = animalRewards != null ? animalRewards : "";
            this.animalXpRewards = animalXpRewards != null ? animalXpRewards : "";
        }

        public static double getDefaultRewardForAnimal(String wildlifeId) {
            if (wildlifeId == null) {
                return 40.0;
            }
            return switch (wildlifeId.toLowerCase(Locale.ROOT)) {
                case "alpha_stag" -> 120.0;
                case "bear" -> 85.0;
                case "stag" -> 60.0;
                case "boar_tusked" -> 60.0;
                case "boar_tuskless" -> 40.0;
                case "deer" -> 40.0;
                case "rabbit" -> 20.0;
                default -> 40.0;
            };
        }

        public double getAnimalReward(String wildlifeId) {
            if (wildlifeId == null) {
                return 40.0;
            }
            String key = wildlifeId.toLowerCase(Locale.ROOT);
            if (this.animalRewards != null && !this.animalRewards.trim().isEmpty()) {
                String[] pairs;
                for (String p : pairs = this.animalRewards.split(";")) {
                    String[] kv = p.split(":");
                    if (kv.length != 2 || !kv[0].trim().equalsIgnoreCase(key)) continue;
                    try {
                        return Double.parseDouble(kv[1].trim());
                    }
                    catch (Exception exception) {
                        // empty catch block
                    }
                }
            }
            return HunterLevelWeaponData.getDefaultRewardForAnimal(key);
        }

        public static String buildAnimalRewardsString(Map<String, Double> map) {
            if (map == null || map.isEmpty()) {
                return "";
            }
            StringBuilder sb = new StringBuilder();
            for (Map.Entry<String, Double> entry : map.entrySet()) {
                if (sb.length() > 0) {
                    sb.append(";");
                }
                sb.append(entry.getKey()).append(":").append(String.format(Locale.ROOT, "%.2f", entry.getValue()));
            }
            return sb.toString();
        }

        public static int getDefaultXpForAnimal(String wildlifeId) {
            if (wildlifeId == null) {
                return 40;
            }
            return switch (wildlifeId.toLowerCase(Locale.ROOT)) {
                case "alpha_stag" -> 120;
                case "bear" -> 80;
                case "stag", "boar_tusked" -> 60;
                case "boar_tuskless", "deer" -> 40;
                case "rabbit" -> 20;
                default -> 40;
            };
        }

        public int getAnimalXpReward(String wildlifeId) {
            if (wildlifeId == null) {
                return 40;
            }
            String key = wildlifeId.toLowerCase(Locale.ROOT);
            if (this.animalXpRewards != null && !this.animalXpRewards.trim().isEmpty()) {
                String[] pairs;
                for (String p : pairs = this.animalXpRewards.split(";")) {
                    String[] kv = p.split(":");
                    if (kv.length != 2 || !kv[0].trim().equalsIgnoreCase(key)) continue;
                    try {
                        return Integer.parseInt(kv[1].trim());
                    }
                    catch (Exception exception) {
                        // empty catch block
                    }
                }
            }
            return HunterLevelWeaponData.getDefaultXpForAnimal(key);
        }

        public static String buildAnimalXpRewardsString(Map<String, Integer> map) {
            if (map == null || map.isEmpty()) {
                return "";
            }
            StringBuilder sb = new StringBuilder();
            for (Map.Entry<String, Integer> entry : map.entrySet()) {
                if (sb.length() > 0) {
                    sb.append(";");
                }
                sb.append(entry.getKey()).append(":").append(entry.getValue());
            }
            return sb.toString();
        }
    }

    public static class HunterProgress {
        public final int level;
        public final int xp;
        public final int animalsHunted;
        public final int perfectCuts;
        public final double unpaidMoney;
        public final int unpaidXp;
        public final double totalMoney;

        public HunterProgress(int level, int xp, int animalsHunted, int perfectCuts, double unpaidMoney, int unpaidXp, double totalMoney) {
            this.level = level;
            this.xp = xp;
            this.animalsHunted = animalsHunted;
            this.perfectCuts = perfectCuts;
            this.unpaidMoney = unpaidMoney;
            this.unpaidXp = unpaidXp;
            this.totalMoney = totalMoney;
        }
    }
}
