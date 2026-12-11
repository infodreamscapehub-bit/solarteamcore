package ro.solarstudios.flowcity.egk.utility.primarie;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import ro.solarstudios.flowcity.egk.core.db.DatabaseManager;
import ro.solarstudios.flowcity.egk.core.db.SQLDialectHelper;
import ro.solarstudios.flowcity.egk.utility.EUtility;

public class PrimarieDatabase {
    private static final Gson GSON = new Gson();
    private static final Type MEMBER_LIST_TYPE = new TypeToken<List<String>>(){}.getType();
    private static final Map<Integer, Firma> FIRME = new ConcurrentHashMap<Integer, Firma>();
    private static final Map<String, String> CONFIG = new ConcurrentHashMap<String, String>();

    public static void init() {
        DatabaseManager.queryAsync(conn -> {
            try (Statement stmt = conn.createStatement();){
                stmt.execute(SQLDialectHelper.format("CREATE TABLE IF NOT EXISTS primarie_config (config_key VARCHAR(64) PRIMARY KEY, config_value TEXT NOT NULL)"));
                String ai = SQLDialectHelper.isMySQL ? "AUTO_INCREMENT" : "AUTOINCREMENT";
                stmt.execute(SQLDialectHelper.format("CREATE TABLE IF NOT EXISTS primarie_firme (id INTEGER PRIMARY KEY " + ai + ", nume VARCHAR(128) NOT NULL, tip VARCHAR(64) NOT NULL, proprietar_uuid VARCHAR(36) NOT NULL, proprietar_nume VARCHAR(32) NOT NULL, locatie_x DOUBLE NOT NULL, locatie_y DOUBLE NOT NULL, locatie_z DOUBLE NOT NULL, membri TEXT NOT NULL, status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE')"));
                try {
                    stmt.execute(SQLDialectHelper.format("ALTER TABLE primarie_firme ADD COLUMN comanda_membri TEXT"));
                }
                catch (Exception exception) {
                    // empty catch block
                }
                PrimarieDatabase.checkDefaultConfig(stmt, "budget", "50000");
                PrimarieDatabase.checkDefaultConfig(stmt, "tax_rate", "5");
                PrimarieDatabase.checkDefaultConfig(stmt, "license_price", "250");
                PrimarieDatabase.checkDefaultConfig(stmt, "mayor_announcement", "Bine ati venit in oras! Respectati regulamentul local.");
            }
            catch (Exception e) {
                EUtility.LOGGER.error("Eroare la initializarea bazei de date Primarie", (Throwable)e);
            }
            PrimarieDatabase.loadCache();
            return null;
        });
    }

    private static void checkDefaultConfig(Statement stmt, String key, String defaultValue) throws Exception {
        block18: {
            String query = SQLDialectHelper.format("SELECT 1 FROM primarie_config WHERE config_key = ?");
            try (PreparedStatement ps = stmt.getConnection().prepareStatement(query);){
                ps.setString(1, key);
                try (ResultSet rs = ps.executeQuery();){
                    if (rs.next()) break block18;
                    String insert = SQLDialectHelper.format("INSERT INTO primarie_config (config_key, config_value) VALUES (?, ?)");
                    try (PreparedStatement ps2 = stmt.getConnection().prepareStatement(insert);){
                        ps2.setString(1, key);
                        ps2.setString(2, defaultValue);
                        ps2.executeUpdate();
                    }
                }
            }
        }
    }

    private static void loadCache() {
        DatabaseManager.queryAsync(conn -> {
            try {
                HashMap<String, String> tempConfig = new HashMap<String, String>();
                HashMap<Integer, Firma> tempFirme = new HashMap<Integer, Firma>();
                String queryConfig = SQLDialectHelper.format("SELECT config_key, config_value FROM primarie_config");
                try (PreparedStatement ps = conn.prepareStatement(queryConfig);
                     ResultSet rs = ps.executeQuery();){
                    while (rs.next()) {
                        tempConfig.put(rs.getString("config_key"), rs.getString("config_value"));
                    }
                }
                String queryFirme = SQLDialectHelper.format("SELECT * FROM primarie_firme");
                try (PreparedStatement ps = conn.prepareStatement(queryFirme);
                     ResultSet rs = ps.executeQuery();){
                    while (rs.next()) {
                        int id = rs.getInt("id");
                        String nume = rs.getString("nume");
                        String tip = rs.getString("tip");
                        String pUuid = rs.getString("proprietar_uuid");
                        String pNume = rs.getString("proprietar_nume");
                        double x = rs.getDouble("locatie_x");
                        double y = rs.getDouble("locatie_y");
                        double z = rs.getDouble("locatie_z");
                        String membriJson = rs.getString("membri");
                        String status = rs.getString("status");
                        String cmd = null;
                        try {
                            cmd = rs.getString("comanda_membri");
                        }
                        catch (Exception exception) {
                            // empty catch block
                        }
                        List membri = (List)GSON.fromJson(membriJson, MEMBER_LIST_TYPE);
                        tempFirme.put(id, new Firma(id, nume, tip, pUuid, pNume, x, y, z, membri, status, cmd));
                    }
                }
                for (String k : new ArrayList<String>(CONFIG.keySet())) {
                    if (tempConfig.containsKey(k)) continue;
                    CONFIG.remove(k);
                }
                CONFIG.putAll(tempConfig);
                for (Integer id : new ArrayList<Integer>(FIRME.keySet())) {
                    if (tempFirme.containsKey(id)) continue;
                    FIRME.remove(id);
                }
                FIRME.putAll(tempFirme);
            }
            catch (Exception e) {
                EUtility.LOGGER.error("Eroare la incarcarea cache-ului Primarie", (Throwable)e);
            }
            return null;
        });
    }

    public static Map<Integer, Firma> getFirme() {
        return FIRME;
    }

    public static Map<String, String> getConfig() {
        return CONFIG;
    }

    /** Bugetul orasului = suma conturilor din banca FlowCity (pluginul FlowCityBridge, citit prin reflexie). */
    public static CompletableFuture<Void> updateTotalBudgetCache() {
        try {
            Class<?> bridge = Class.forName("ro.solarstudios.flowcity.bridge.FlowCityBridge", false, findLoader());
            Object inst = bridge.getMethod("getInstance").invoke(null);
            Object bank = inst.getClass().getMethod("bank").invoke(inst);
            double total = ((Number) bank.getClass().getMethod("total").invoke(bank)).doubleValue();
            NumberFormat nf = NumberFormat.getInstance(Locale.US);
            CONFIG.put("budget", nf.format((long) total).replace(",", "."));
        } catch (Throwable e) {
            // fara plugin ramane bugetul setat manual
        }
        return CompletableFuture.completedFuture(null);
    }

    private static ClassLoader findLoader() throws Exception {
        Class<?> bukkit = Class.forName("org.bukkit.Bukkit");
        Object pm = bukkit.getMethod("getPluginManager").invoke(null);
        Object plugin = pm.getClass().getMethod("getPlugin", String.class).invoke(pm, "FlowCityBridge");
        if (plugin == null) throw new IllegalStateException("FlowCityBridge lipseste");
        return plugin.getClass().getClassLoader();
    }

    public static String getConfigValue(String key, String defaultValue) {
        return CONFIG.getOrDefault(key, defaultValue);
    }

    public static void setConfigValue(String key, String value) {
        CONFIG.put(key, value);
        DatabaseManager.queryAsync(conn -> {
            String sql = SQLDialectHelper.format(SQLDialectHelper.isMySQL ? "INSERT INTO primarie_config (config_key, config_value) VALUES (?, ?) ON DUPLICATE KEY UPDATE config_value = ?" : "INSERT OR REPLACE INTO primarie_config (config_key, config_value) VALUES (?, ?)");
            try (PreparedStatement ps = conn.prepareStatement(sql);){
                ps.setString(1, key);
                ps.setString(2, value);
                if (SQLDialectHelper.isMySQL) {
                    ps.setString(3, value);
                }
                ps.executeUpdate();
            }
            catch (Exception e) {
                EUtility.LOGGER.error("Eroare la salvarea configuratiei primariei: " + key, (Throwable)e);
            }
            return null;
        });
    }

    public static void addFirma(String nume, String tip, String propUuid, String propNume, double x, double y, double z) {
        DatabaseManager.queryAsync(conn -> {
            String sql = SQLDialectHelper.format("INSERT INTO primarie_firme (nume, tip, proprietar_uuid, proprietar_nume, locatie_x, locatie_y, locatie_z, membri, status, comanda_membri) VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'ACTIVE', ?)");
            try (PreparedStatement ps = conn.prepareStatement(sql, 1);){
                ps.setString(1, nume);
                ps.setString(2, tip);
                ps.setString(3, propUuid);
                ps.setString(4, propNume);
                ps.setDouble(5, x);
                ps.setDouble(6, y);
                ps.setDouble(7, z);
                ps.setString(8, GSON.toJson(new ArrayList()));
                ps.setString(9, "/orga addmember %player% %firm%");
                ps.executeUpdate();
                try (ResultSet generatedKeys = ps.getGeneratedKeys();){
                    if (generatedKeys.next()) {
                        int id = generatedKeys.getInt(1);
                        FIRME.put(id, new Firma(id, nume, tip, propUuid, propNume, x, y, z, new ArrayList<String>(), "ACTIVE", "/orga addmember %player% %firm%"));
                    }
                }
            }
            catch (Exception e) {
                EUtility.LOGGER.error("Eroare la inregistrarea firmei noi", (Throwable)e);
            }
            return null;
        });
    }

    public static void toggleFirmaStatus(int id) {
        Firma f = FIRME.get(id);
        if (f != null) {
            String newStatus;
            f.status = newStatus = f.status.equals("ACTIVE") ? "SUSPENDED" : "ACTIVE";
            DatabaseManager.queryAsync(conn -> {
                String sql = SQLDialectHelper.format("UPDATE primarie_firme SET status = ? WHERE id = ?");
                try (PreparedStatement ps = conn.prepareStatement(sql);){
                    ps.setString(1, newStatus);
                    ps.setInt(2, id);
                    ps.executeUpdate();
                }
                catch (Exception e) {
                    EUtility.LOGGER.error("Eroare la schimbarea statusului firmei: " + id, (Throwable)e);
                }
                return null;
            });
        }
    }

    public static void deleteFirma(int id) {
        FIRME.remove(id);
        DatabaseManager.queryAsync(conn -> {
            String sql = SQLDialectHelper.format("DELETE FROM primarie_firme WHERE id = ?");
            try (PreparedStatement ps = conn.prepareStatement(sql);){
                ps.setInt(1, id);
                ps.executeUpdate();
            }
            catch (Exception e) {
                EUtility.LOGGER.error("Eroare la stergerea firmei: " + id, (Throwable)e);
            }
            return null;
        });
    }

    public static void updateFirmaDetails(int id, String newName, String newType, String newOwner) {
        Firma f = FIRME.get(id);
        if (f != null) {
            f.nume = newName;
            f.tip = newType;
            f.proprietarNume = newOwner;
            DatabaseManager.queryAsync(conn -> {
                String sql = SQLDialectHelper.format("UPDATE primarie_firme SET nume = ?, tip = ?, proprietar_nume = ? WHERE id = ?");
                try (PreparedStatement ps = conn.prepareStatement(sql);){
                    ps.setString(1, newName);
                    ps.setString(2, newType);
                    ps.setString(3, newOwner);
                    ps.setInt(4, id);
                    ps.executeUpdate();
                }
                catch (Exception e) {
                    EUtility.LOGGER.error("Eroare la actualizarea detaliilor firmei: " + id, (Throwable)e);
                }
                return null;
            });
        }
    }

    public static void updateFirmaOwner(int id, String uuid, String name) {
        Firma f = FIRME.get(id);
        if (f != null) {
            f.proprietarUuid = uuid;
            f.proprietarNume = name;
            DatabaseManager.queryAsync(conn -> {
                String sql = SQLDialectHelper.format("UPDATE primarie_firme SET proprietar_uuid = ?, proprietar_nume = ? WHERE id = ?");
                try (PreparedStatement ps = conn.prepareStatement(sql);){
                    ps.setString(1, uuid);
                    ps.setString(2, name);
                    ps.setInt(3, id);
                    ps.executeUpdate();
                }
                catch (Exception e) {
                    EUtility.LOGGER.error("Eroare la actualizarea proprietarului firmei: " + id, (Throwable)e);
                }
                return null;
            });
        }
    }

    public static void updateFirmaCommand(int id, String cmd) {
        Firma f = FIRME.get(id);
        if (f != null) {
            f.comandaMembri = cmd;
            DatabaseManager.queryAsync(conn -> {
                String sql = SQLDialectHelper.format("UPDATE primarie_firme SET comanda_membri = ? WHERE id = ?");
                try (PreparedStatement ps = conn.prepareStatement(sql);){
                    ps.setString(1, cmd);
                    ps.setInt(2, id);
                    ps.executeUpdate();
                }
                catch (Exception e) {
                    EUtility.LOGGER.error("Eroare la actualizarea comenzii firmei: " + id, (Throwable)e);
                }
                return null;
            });
        }
    }

    public static void updateFirmaMembri(int id, List<String> membri) {
        Firma f = FIRME.get(id);
        if (f != null) {
            f.membri = membri;
            String json = GSON.toJson(membri);
            DatabaseManager.queryAsync(conn -> {
                String sql = SQLDialectHelper.format("UPDATE primarie_firme SET membri = ? WHERE id = ?");
                try (PreparedStatement ps = conn.prepareStatement(sql);){
                    ps.setString(1, json);
                    ps.setInt(2, id);
                    ps.executeUpdate();
                }
                catch (Exception e) {
                    EUtility.LOGGER.error("Eroare la actualizarea membrilor firmei: " + id, (Throwable)e);
                }
                return null;
            });
        }
    }

    public static class Firma {
        public int id;
        public String nume;
        public String tip;
        public String proprietarUuid;
        public String proprietarNume;
        public double x;
        public double y;
        public double z;
        public List<String> membri;
        public String status;
        public String comandaMembri;

        public Firma(int id, String nume, String tip, String proprietarUuid, String proprietarNume, double x, double y, double z, List<String> membri, String status, String comandaMembri) {
            this.id = id;
            this.nume = nume;
            this.tip = tip;
            this.proprietarUuid = proprietarUuid;
            this.proprietarNume = proprietarNume;
            this.x = x;
            this.y = y;
            this.z = z;
            this.membri = membri != null ? membri : new ArrayList();
            this.status = status != null ? status : "ACTIVE";
            this.comandaMembri = comandaMembri != null ? comandaMembri : "/orga addmember %player% %firm%";
        }
    }
}
