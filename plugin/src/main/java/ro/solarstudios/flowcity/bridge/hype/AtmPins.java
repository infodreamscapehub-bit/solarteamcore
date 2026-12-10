package ro.solarstudios.flowcity.bridge.hype;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.configuration.file.YamlConfiguration;

/** PIN-urile ATM: doar hash + salt in atm-pins.yml; starea de deblocare/greseli e doar in memorie. */
public final class AtmPins {
    private final File file;
    private final YamlConfiguration yml;
    private final Map<UUID, Long> unlockedUntil = new HashMap<>();
    private final Map<UUID, Integer> fails = new HashMap<>();
    private final Map<UUID, Integer> rounds = new HashMap<>();
    private final Map<UUID, Long> lockedUntil = new HashMap<>();

    public AtmPins(File dataFolder) {
        this.file = new File(dataFolder, "atm-pins.yml");
        this.yml = YamlConfiguration.loadConfiguration(file);
    }

    public boolean has(UUID u) {
        return yml.contains(u + ".hash");
    }

    public boolean unlocked(UUID u) {
        if (!has(u)) return true;
        Long t = unlockedUntil.get(u);
        return t != null && t > System.currentTimeMillis();
    }

    public int lockLeft(UUID u) {
        Long t = lockedUntil.get(u);
        if (t == null) return 0;
        long left = t - System.currentTimeMillis();
        return left <= 0 ? 0 : (int) ((left + 999) / 1000);
    }

    public int triesLeft(UUID u) {
        return Math.max(0, AtmPinRules.MAX_TRIES - fails.getOrDefault(u, 0));
    }

    /** true daca PIN-ul e corect (si deblocheaza sesiunea). */
    public boolean verify(UUID u, String pin) {
        if (!has(u) || lockLeft(u) > 0) return false;
        boolean ok = AtmPinRules.verify(pin, yml.getString(u + ".salt"), yml.getString(u + ".hash"));
        if (ok) {
            fails.remove(u);
            rounds.remove(u);
            unlockedUntil.put(u, System.currentTimeMillis() + AtmPinRules.UNLOCK_MS);
            return true;
        }
        int f = fails.merge(u, 1, Integer::sum);
        if (f >= AtmPinRules.MAX_TRIES) {
            int r = rounds.merge(u, 1, Integer::sum);
            lockedUntil.put(u, System.currentTimeMillis() + AtmPinRules.lockSeconds(r) * 1000L);
            fails.remove(u);
        }
        return false;
    }

    public void set(UUID u, String pin) {
        String salt = AtmPinRules.newSalt();
        yml.set(u + ".salt", salt);
        yml.set(u + ".hash", AtmPinRules.hash(pin, salt));
        fails.remove(u);
        rounds.remove(u);
        unlockedUntil.put(u, System.currentTimeMillis() + AtmPinRules.UNLOCK_MS);
        save();
    }

    public void lock(UUID u) {
        unlockedUntil.remove(u);
    }

    public void forget(UUID u) {
        unlockedUntil.remove(u);
    }

    private void save() {
        try {
            yml.save(file);
        } catch (IOException ignored) {
            // best effort
        }
    }
}
