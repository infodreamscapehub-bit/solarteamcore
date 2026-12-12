package ro.solarstudios.flowcity.egk.mecanic.database;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import ro.solarstudios.flowcity.egk.core.db.DatabaseManager;
import ro.solarstudios.flowcity.egk.mecanic.EMecanic;

public class MecanicDatabase {
    public static CompletableFuture<Void> init() {
        return DatabaseManager.queryAsync(conn -> {
            try (Statement stmt = conn.createStatement();){
                stmt.execute("    CREATE TABLE IF NOT EXISTS emecanic_zones (\n        id INTEGER PRIMARY KEY AUTOINCREMENT,\n        name TEXT UNIQUE NOT NULL,\n        world TEXT NOT NULL,\n        x REAL NOT NULL,\n        y REAL NOT NULL,\n        z REAL NOT NULL,\n        radius REAL NOT NULL\n    )\n");
                stmt.execute("    CREATE TABLE IF NOT EXISTS emecanic_prices (\n        item_id TEXT PRIMARY KEY,\n        price REAL NOT NULL\n    )\n");
                stmt.execute("    INSERT OR IGNORE INTO emecanic_prices (item_id, price)\n    VALUES ('color_change', 500.0)\n");
            }
            catch (Exception e) {
                EMecanic.LOGGER.error("Eroare la crearea tabelelor din baza de date pentru eMecanic", (Throwable)e);
            }
            return null;
        });
    }

    public static CompletableFuture<Boolean> addZone(String name, String world, double x, double y, double z, double radius) {
        return DatabaseManager.queryAsync(conn -> {
            Boolean bl;
            block8: {
                String sql = "INSERT INTO emecanic_zones (name, world, x, y, z, radius) VALUES (?, ?, ?, ?, ?, ?)";
                PreparedStatement pstmt = conn.prepareStatement(sql);
                try {
                    pstmt.setString(1, name);
                    pstmt.setString(2, world);
                    pstmt.setDouble(3, x);
                    pstmt.setDouble(4, y);
                    pstmt.setDouble(5, z);
                    pstmt.setDouble(6, radius);
                    bl = pstmt.executeUpdate() > 0;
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
                    catch (Exception e) {
                        EMecanic.LOGGER.error("Eroare la salvarea zonei de mecanic: " + name, (Throwable)e);
                        return false;
                    }
                }
                pstmt.close();
            }
            return bl;
        });
    }

    public static CompletableFuture<Boolean> removeZone(String name) {
        return DatabaseManager.queryAsync(conn -> {
            Boolean bl;
            block8: {
                String sql = "DELETE FROM emecanic_zones WHERE name = ?";
                PreparedStatement pstmt = conn.prepareStatement(sql);
                try {
                    pstmt.setString(1, name);
                    bl = pstmt.executeUpdate() > 0;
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
                    catch (Exception e) {
                        EMecanic.LOGGER.error("Eroare la stergerea zonei de mecanic: " + name, (Throwable)e);
                        return false;
                    }
                }
                pstmt.close();
            }
            return bl;
        });
    }

    public static CompletableFuture<List<MechanicZone>> getAllZones() {
        return DatabaseManager.queryAsync(conn -> {
            ArrayList<MechanicZone> zones = new ArrayList<MechanicZone>();
            String sql = "SELECT * FROM emecanic_zones";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);
                 ResultSet rs = pstmt.executeQuery();){
                while (rs.next()) {
                    zones.add(new MechanicZone(rs.getInt("id"), rs.getString("name"), rs.getString("world"), rs.getDouble("x"), rs.getDouble("y"), rs.getDouble("z"), rs.getDouble("radius")));
                }
            }
            catch (Exception e) {
                EMecanic.LOGGER.error("Eroare la citirea zonelor de mecanic", (Throwable)e);
            }
            return zones;
        });
    }

    public static CompletableFuture<Map<String, Double>> getAllPrices() {
        return DatabaseManager.queryAsync(conn -> {
            HashMap<String, Double> prices = new HashMap<String, Double>();
            String sql = "SELECT * FROM emecanic_prices";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);
                 ResultSet rs = pstmt.executeQuery();){
                while (rs.next()) {
                    prices.put(rs.getString("item_id"), rs.getDouble("price"));
                }
            }
            catch (Exception e) {
                EMecanic.LOGGER.error("Eroare la citirea preturilor de mecanic", (Throwable)e);
            }
            return prices;
        });
    }

    public static CompletableFuture<Boolean> savePrice(String itemId, double price) {
        return DatabaseManager.queryAsync(conn -> {
            Boolean bl;
            block8: {
                String sql = "INSERT INTO emecanic_prices (item_id, price) VALUES (?, ?) ON CONFLICT(item_id) DO UPDATE SET price=excluded.price";
                PreparedStatement pstmt = conn.prepareStatement(sql);
                try {
                    pstmt.setString(1, itemId);
                    pstmt.setDouble(2, price);
                    bl = pstmt.executeUpdate() > 0;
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
                    catch (Exception e) {
                        EMecanic.LOGGER.error("Eroare la salvarea pretului pentru: " + itemId, (Throwable)e);
                        return false;
                    }
                }
                pstmt.close();
            }
            return bl;
        });
    }

    public record MechanicZone(int id, String name, String world, double x, double y, double z, double radius) {
    }
}
