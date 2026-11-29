package ro.solarstudios.flowcity.bridge.fpay;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import java.util.logging.Logger;
import ro.solarstudios.flowcity.bridge.eadmin.Db;

/**
 * Persistenta FLOWCITY PAY: documente JSON in tabela SQLite {@code fpay_doc(kind, id, json)}, cheie primara (kind, id), id = UUID.
 * Totul se citeste in memorie la pornire; fiecare scriere merge si in baza de date (write-through, pe thread-ul DB).
 * Soldurile NU sunt aici: raman in {@code core_bank} (acelasi motor ca ATM-ul).
 */
public final class PayStore {
    private final Db db;
    private final Map<String, Map<String, JsonObject>> docs = new LinkedHashMap<>();

    public PayStore(Db db, Logger log) {
        this.db = db;
        try {
            db.async(c -> {
                try (Statement st = c.createStatement()) {
                    st.execute("CREATE TABLE IF NOT EXISTS fpay_doc (kind TEXT NOT NULL, id TEXT NOT NULL, json TEXT NOT NULL, PRIMARY KEY(kind, id))");
                    try (ResultSet rs = st.executeQuery("SELECT kind, id, json FROM fpay_doc")) {
                        while (rs.next()) {
                            try {
                                docs.computeIfAbsent(rs.getString(1), k -> new LinkedHashMap<>())
                                    .put(rs.getString(2), JsonParser.parseString(rs.getString(3)).getAsJsonObject());
                            } catch (RuntimeException e) {
                                log.warning("fpay: document stricat " + rs.getString(1) + "/" + rs.getString(2));
                            }
                        }
                    }
                }
                return null;
            }).get(20, TimeUnit.SECONDS);
        } catch (Exception e) {
            log.warning("fpay: nu pot incarca datele: " + e);
        }
    }

    public synchronized JsonObject get(String kind, String id) {
        Map<String, JsonObject> m = docs.get(kind);
        return m == null ? null : m.get(id);
    }

    /** Salveaza (sau inlocuieste) documentul; id-ul trebuie sa fie un UUID (sau un UUID compus cu sufix). */
    public synchronized void put(String kind, String id, JsonObject o) {
        docs.computeIfAbsent(kind, k -> new LinkedHashMap<>()).put(id, o);
        final String json = o.toString();
        db.run(c -> {
            try (PreparedStatement ps = c.prepareStatement("INSERT OR REPLACE INTO fpay_doc(kind, id, json) VALUES (?,?,?)")) {
                ps.setString(1, kind);
                ps.setString(2, id);
                ps.setString(3, json);
                ps.executeUpdate();
            }
            return null;
        });
    }

    public synchronized List<JsonObject> all(String kind, Predicate<JsonObject> f) {
        List<JsonObject> out = new ArrayList<>();
        Map<String, JsonObject> m = docs.get(kind);
        if (m != null) for (JsonObject o : m.values()) if (f == null || f.test(o)) out.add(o);
        return out;
    }

    public synchronized int count(String kind) {
        Map<String, JsonObject> m = docs.get(kind);
        return m == null ? 0 : m.size();
    }
}
