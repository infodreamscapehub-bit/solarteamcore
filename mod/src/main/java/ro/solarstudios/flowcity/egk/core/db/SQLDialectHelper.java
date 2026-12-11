package ro.solarstudios.flowcity.egk.core.db;

import java.sql.Connection;

/** In EGK traducea SQL-ul SQLite in MySQL; aici folosim doar SQLite, deci nu schimba nimic. */
public final class SQLDialectHelper {
    public static volatile boolean isMySQL = false;

    private SQLDialectHelper() {}

    public static String format(String sql) {
        return sql;
    }

    public static Connection wrapConnection(Connection c) {
        return c;
    }
}
