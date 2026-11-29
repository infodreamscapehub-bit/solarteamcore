package ro.solarstudios.flowcity.bridge.notify;

import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Reguli pure (fara Bukkit, testabile): limitare de ritm, grupare de duplicate, retentie, curatare de text. */
public final class NotifyRules {
    private NotifyRules() {}

    // ------------------------------------------------------------------ text

    public static String clip(String s, int max) {
        if (s == null) return "";
        String t = s.replaceAll("[\\p{Cntrl}]", " ").replaceAll("\\s{2,}", " ").trim();
        return t.length() > max ? t.substring(0, max) : t;
    }

    // ------------------------------------------------------------------ limitare de ritm

    /**
     * Galeata cu jetoane per jucator: {@code perSecond} jetoane noi pe secunda, cel mult {@code burst} la un moment dat.
     * Notificarile IMPORTANT sau peste trec intotdeauna (si consuma un jeton daca exista), CRITICAL nu sunt limitate niciodata.
     */
    public static final class RateLimiter {
        private final double perSecond;
        private final double burst;
        private final Map<UUID, double[]> state = new HashMap<>(); // [jetoane, ultimul moment]
        private long limited;

        public RateLimiter(double perSecond, double burst) {
            this.perSecond = Math.max(0.1, perSecond);
            this.burst = Math.max(1, burst);
        }

        public synchronized boolean allow(UUID u, NotifyCategory.Prio prio, long nowMs) {
            double[] s = state.get(u);
            if (s == null) {
                s = new double[] {burst, nowMs};
                state.put(u, s);
            }
            s[0] = Math.min(burst, s[0] + Math.max(0, nowMs - s[1]) / 1000.0 * perSecond);
            s[1] = nowMs;
            if (prio == NotifyCategory.Prio.CRITICAL) return true;
            if (s[0] >= 1) {
                s[0] -= 1;
                return true;
            }
            if (prio.atLeast(NotifyCategory.Prio.IMPORTANT)) return true; // importante nu se pierd
            limited++;
            return false;
        }

        public synchronized long limitedCount() {
            return limited;
        }

        public synchronized void forget(UUID u) {
            state.remove(u);
        }
    }

    // ------------------------------------------------------------------ grupare

    /** Notificari identice (aceeasi categorie, titlu si text) primite in {@code windowMs} se unesc intr-una cu contor. */
    public static final class Grouper {
        public static final class Entry {
            public long id;
            public int count = 1;
            public long lastMs;
        }

        private final long windowMs;
        private final Map<UUID, Map<String, Entry>> byPlayer = new HashMap<>();

        public Grouper(long windowMs) {
            this.windowMs = Math.max(500, windowMs);
        }

        public static String key(NotifyCategory c, String title, String text) {
            return c.name() + "\u0001" + title + "\u0001" + text;
        }

        /** Daca exista o notificare identica recenta o intoarce marita (contor+1); altfel null (apelantul creeaza una noua si o inregistreaza). */
        public synchronized Entry merge(UUID u, String key, long nowMs) {
            Map<String, Entry> m = byPlayer.get(u);
            if (m == null) return null;
            Entry e = m.get(key);
            if (e == null || e.id <= 0 || nowMs - e.lastMs > windowMs) return null;
            e.count++;
            e.lastMs = nowMs;
            return e;
        }

        public synchronized void remember(UUID u, String key, long id, long nowMs) {
            Map<String, Entry> m = byPlayer.computeIfAbsent(u, k -> new LinkedHashMap<>());
            for (Iterator<Entry> it = m.values().iterator(); it.hasNext(); ) {
                if (nowMs - it.next().lastMs > windowMs) it.remove();
            }
            Entry e = new Entry();
            e.id = id;
            e.lastMs = nowMs;
            m.put(key, e);
            while (m.size() > 24) {
                Iterator<Map.Entry<String, Entry>> it = m.entrySet().iterator();
                it.next();
                it.remove();
            }
        }

        public synchronized void forget(UUID u) {
            byPlayer.remove(u);
        }
    }

    // ------------------------------------------------------------------ retentie

    /** Cat timp se pastreaza in istoric o notificare: cele temporare (succes, prioritate mica) expira repede, cele oficiale raman in arhiva. */
    public static long ttlMs(NotifyCategory c, NotifyCategory.Prio effective) {
        long hour = 3_600_000L;
        if (effective.atLeast(NotifyCategory.Prio.IMPORTANT)) return 60 * 24 * hour;
        if (c.group == NotifyCategory.Group.SUCCESS) return 12 * hour;
        if (effective == NotifyCategory.Prio.LOW) return 6 * hour;
        return 72 * hour;
    }

    public static boolean archived(NotifyCategory.Prio effective) {
        return effective.atLeast(NotifyCategory.Prio.IMPORTANT);
    }
}
