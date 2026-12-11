package ro.solarstudios.flowcity.egk.core.db;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Function;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Baza de date a sistemelor portate din EGK (coin shop, scoala de soferi, joburi...): SQLite in lume,
 * world/data/flowcity_egk.db. Driverul SQLite vine cu serverul Arclight (ca la Spigot). Toate interogarile ruleaza pe un
 * singur fir, deci o singura conexiune ajunge. Rescris de la zero (versiunea EGK avea MySQL/Hikari si o verificare
 * ascunsa anti-copiere care nu a fost preluata).
 */
public final class DatabaseManager {
    private static final Logger LOG = LogManager.getLogger("FlowCity-EGK-DB");
    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "FlowCity-EGK-DB");
        t.setDaemon(true);
        return t;
    });
    private static Connection conn;
    private static Path openedFor;

    private DatabaseManager() {}

    public static void init() {
        EXEC.submit(DatabaseManager::getConnection);
    }

    private static Path file() {
        MinecraftServer s = ServerLifecycleHooks.getCurrentServer();
        Path root = s != null ? s.getWorldPath(LevelResource.ROOT) : Path.of(".");
        return root.resolve("data").resolve("flowcity_egk.db");
    }

    /** Conexiunea (se deschide la nevoie; se redeschide daca s-a schimbat lumea). Doar de pe firul bazei de date. */
    public static synchronized Connection getConnection() {
        try {
            Path f = file();
            if (conn != null && !conn.isClosed() && f.equals(openedFor)) return conn;
            if (conn != null) {
                try {
                    conn.close();
                } catch (SQLException ignored) {
                    // inchidem oricum
                }
            }
            Files.createDirectories(f.getParent());
            try {
                Class.forName("org.sqlite.JDBC");
            } catch (ClassNotFoundException e) {
                LOG.error("Driverul SQLite (org.sqlite.JDBC) lipseste: sistemele EGK cu baza de date nu vor merge pe acest server.");
            }
            conn = DriverManager.getConnection("jdbc:sqlite:" + f.toAbsolutePath());
            try (var st = conn.createStatement()) {
                st.execute("PRAGMA journal_mode=WAL");
                st.execute("PRAGMA foreign_keys=ON");
                st.execute("PRAGMA busy_timeout=5000");
                // numele jucatorilor (cautare in panourile admin), completat la intrarea pe server
                st.execute("CREATE TABLE IF NOT EXISTS eadmin_player_names (uuid TEXT PRIMARY KEY, username TEXT NOT NULL)");
            }
            openedFor = f;
            return conn;
        } catch (Exception e) {
            throw new IllegalStateException("Nu pot deschide baza de date EGK", e);
        }
    }

    public static <T> CompletableFuture<T> queryAsync(Function<Connection, T> action) {
        return CompletableFuture.supplyAsync(() -> action.apply(getConnection()), EXEC);
    }

    /** Tine minte numele jucatorului (pentru cautarile din panourile admin). */
    public static void rememberName(java.util.UUID uuid, String name) {
        queryAsync(c -> {
            try (var ps = c.prepareStatement("INSERT INTO eadmin_player_names(uuid,username) VALUES(?,?) ON CONFLICT(uuid) DO UPDATE SET username=excluded.username")) {
                ps.setString(1, uuid.toString());
                ps.setString(2, name);
                ps.executeUpdate();
            } catch (SQLException e) {
                LOG.warn("Nu am putut salva numele jucatorului: " + e.getMessage());
            }
            return null;
        });
    }

    public static ExecutorService getExecutor() {
        return EXEC;
    }

    public static synchronized void shutdown() {
        if (conn != null) {
            try {
                conn.close();
            } catch (SQLException ignored) {
                // la oprire
            }
            conn = null;
        }
    }
}
