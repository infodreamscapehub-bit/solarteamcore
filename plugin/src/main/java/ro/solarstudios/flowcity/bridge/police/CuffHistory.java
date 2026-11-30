package ro.solarstudios.flowcity.bridge.police;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.UUID;
import ro.solarstudios.flowcity.bridge.items.ItemDb;

/** Istoricul cătușelor (încătușări, eliberări, escortări, transport) și jurnalul de acces la dovezi, în SQLite-ul comun. */
public final class CuffHistory {
    private final ItemDb db;

    public CuffHistory(ItemDb db) {
        this.db = db;
    }

    public void event(String event, UUID target, String targetName, UUID officer, String officerName, String detail) {
        db.exec("INSERT INTO fc_cuff_hist(ts,event,target,target_name,officer,officer_name,detail) VALUES (?,?,?,?,?,?,?)", System.currentTimeMillis(), event,
            target == null ? "" : target.toString(), nz(targetName), officer == null ? "" : officer.toString(), nz(officerName), clip(detail, 160));
    }

    public void escortStart(UUID target, String targetName, UUID officer, String officerName, String how) {
        db.exec("INSERT INTO fc_escort(target,target_name,officer,officer_name,start,end,how) VALUES (?,?,?,?,?,0,?)", target.toString(), nz(targetName), officer.toString(),
            nz(officerName), System.currentTimeMillis(), nz(how));
    }

    public void escortEnd(UUID target) {
        db.exec("UPDATE fc_escort SET end=? WHERE target=? AND end=0", System.currentTimeMillis(), target.toString());
    }

    /** La pornire: escortele ramase deschise dupa un restart se inchid (escortarea nu se pastreaza peste restart). */
    public void closeStaleEscorts() {
        db.exec("UPDATE fc_escort SET end=start WHERE end=0");
    }

    public void access(UUID viewer, String viewerName, long session, String action, String detail) {
        db.exec("INSERT INTO fc_evid_access(ts,viewer,viewer_name,session,action,detail) VALUES (?,?,?,?,?,?)", System.currentTimeMillis(), viewer == null ? "" : viewer.toString(),
            nz(viewerName), session, action, clip(detail, 120));
    }

    /** Ultimele evenimente (cel mult 60), optional pentru o singura tinta. Ruleaza in thread-ul DB; folosit prin {@link ItemDb#query}. */
    public static JsonArray recent(java.sql.Connection c, String target, int limit) throws java.sql.SQLException {
        JsonArray a = new JsonArray();
        String sql = "SELECT ts,event,target_name,officer_name,detail FROM fc_cuff_hist" + (target == null || target.isEmpty() ? "" : " WHERE target=?") + " ORDER BY id DESC LIMIT ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            int i = 1;
            if (target != null && !target.isEmpty()) ps.setString(i++, target);
            ps.setInt(i, Math.max(1, Math.min(60, limit)));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    JsonObject o = new JsonObject();
                    o.addProperty("ts", rs.getLong(1));
                    o.addProperty("event", rs.getString(2));
                    o.addProperty("target", rs.getString(3));
                    o.addProperty("officer", rs.getString(4));
                    o.addProperty("detail", rs.getString(5));
                    a.add(o);
                }
            }
        }
        return a;
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    private static String clip(String s, int n) {
        if (s == null) return "";
        s = s.replace('\n', ' ');
        return s.length() > n ? s.substring(0, n) : s;
    }
}
