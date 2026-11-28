package ro.solarstudios.flowcity.bridge.battlepass;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bukkit.configuration.file.YamlConfiguration;

/** Progresul Battle Pass pe UUID si sezon (xp, premium, recompense luate, achizitii), in battlepass-data.yml. */
public final class ProgressStore {
    private final YamlConfiguration data;
    private boolean dirty;

    public ProgressStore(YamlConfiguration data) {
        this.data = data;
    }

    public static ProgressStore load(File f) {
        return new ProgressStore(YamlConfiguration.loadConfiguration(f));
    }

    public YamlConfiguration raw() {
        return data;
    }

    public boolean dirty() {
        return dirty;
    }

    public void touch() {
        dirty = true;
    }

    private static String base(UUID u, String season) {
        return "players." + u + "." + season + ".";
    }

    public long xp(UUID u, String season) {
        return data.getLong(base(u, season) + "xp", 0);
    }

    public void setXp(UUID u, String season, long xp) {
        data.set(base(u, season) + "xp", Math.max(0, xp));
        dirty = true;
    }

    public boolean premium(UUID u, String season) {
        return data.getBoolean(base(u, season) + "premium", false);
    }

    public void setPremium(UUID u, String season, boolean on) {
        data.set(base(u, season) + "premium", on);
        dirty = true;
    }

    private String claimKey(UUID u, String season, boolean premiumTrack) {
        return base(u, season) + (premiumTrack ? "claimed_premium" : "claimed_free");
    }

    public Set<Integer> claimed(UUID u, String season, boolean premiumTrack) {
        List<Integer> l = data.getIntegerList(claimKey(u, season, premiumTrack));
        // formatul vechi: o singura lista "claimed" = traseul FREE
        if (l.isEmpty() && !premiumTrack) l = data.getIntegerList(base(u, season) + "claimed");
        return new LinkedHashSet<Integer>(l);
    }

    /** Marcheaza nivelul ca luat. False daca era deja luat (a doua revendicare nu mai da nimic). */
    public boolean markClaimed(UUID u, String season, boolean premiumTrack, int level) {
        Set<Integer> s = claimed(u, season, premiumTrack);
        if (!s.add(level)) return false;
        data.set(claimKey(u, season, premiumTrack), new ArrayList<Integer>(s));
        dirty = true;
        return true;
    }

    /** Achizitii / acordari de premium: "ts|suma|tip|nota". */
    public void addPurchase(UUID u, String season, long ts, double cost, String kind, String note) {
        List<String> l = new ArrayList<String>(data.getStringList(base(u, season) + "purchases"));
        l.add(ts + "|" + (long) cost + "|" + kind + "|" + (note == null ? "" : note.replace('|', '/')));
        data.set(base(u, season) + "purchases", l);
        dirty = true;
    }

    public List<String> purchases(UUID u, String season) {
        return data.getStringList(base(u, season) + "purchases");
    }

    /** UUID-urile care au progres in sezonul dat. */
    public List<UUID> players(String season) {
        List<UUID> out = new ArrayList<UUID>();
        if (!data.isConfigurationSection("players")) return out;
        for (String k : data.getConfigurationSection("players").getKeys(false)) {
            if (!data.isConfigurationSection("players." + k + "." + season)) continue;
            try {
                out.add(UUID.fromString(k));
            } catch (IllegalArgumentException ignored) {
                // cheie straina: o sar
            }
        }
        return out;
    }

    public void save(File f) throws IOException {
        data.save(f);
        dirty = false;
    }
}
