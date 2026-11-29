package ro.solarstudios.flowcity.bridge.cityservices;

import java.util.List;
import java.util.Random;
import ro.solarstudios.flowcity.bridge.cityservices.CityModel.License;
import ro.solarstudios.flowcity.bridge.cityservices.CityModel.Status;
import ro.solarstudios.flowcity.bridge.cityservices.CityModel.Stored;

/** Reguli pure: stare afisata, expirare, corectura examenului, trasee. Fara Bukkit. */
public final class CityRules {
    public static final long DAY = 24L * 3600_000L;

    private CityRules() {}

    public static Status status(License l, long now, int warnDays) {
        if (l == null) return null;
        if (l.stored == Stored.REVOKED) return Status.REVOKED;
        if (l.stored == Stored.SUSPENDED) return Status.SUSPENDED;
        if (l.expires <= now) return Status.EXPIRED;
        if (l.expires - now <= warnDays * DAY) return Status.EXPIRING;
        return Status.ACTIVE;
    }

    /** Documentul da drepturi (permis LuckPerms, acces la magazin de arme etc.) doar daca e ACTIVE sau EXPIRING. */
    public static boolean grants(Status s) {
        return s == Status.ACTIVE || s == Status.EXPIRING;
    }

    public static int daysLeft(License l, long now) {
        long left = l.expires - now;
        if (left <= 0) return 0;
        return (int) ((left + DAY - 1) / DAY);
    }

    /** Reinnoirea porneste de la data expirarii daca documentul e inca valabil, altfel de la acum (fara zile "furate"). */
    public static long renewedExpiry(long currentExpiry, long now, int validDays) {
        long base = currentExpiry > now ? currentExpiry : now;
        return base + validDays * DAY;
    }

    /** Se poate reinnoi doar in fereastra dinaintea expirarii sau dupa expirare. */
    public static boolean inRenewWindow(License l, long now, int windowDays) {
        return l.expires - now <= windowDays * DAY;
    }

    public static double fee(CityModel.Def d, CityModel.Kind k) {
        double f = k == CityModel.Kind.RENEW ? d.renewFee : k == CityModel.Kind.DUPLICATE ? d.duplicateFee : d.fee;
        return Math.max(0, Math.round(f * 100.0) / 100.0);
    }

    /** Scor in procente; raspunsurile lipsa/gresite conteaza 0. */
    public static int scorePct(int[] given, int[] key) {
        if (key == null || key.length == 0) return 0;
        int ok = 0;
        for (int i = 0; i < key.length; i++) if (given != null && i < given.length && given[i] == key[i]) ok++;
        return ok * 100 / key.length;
    }

    public static boolean passed(int pct, int passPct) {
        return pct >= passPct;
    }

    /** Alege n indici distincti din total, amestecati (examen diferit la fiecare incercare). */
    public static int[] pick(int total, int n, Random rnd) {
        int k = Math.max(0, Math.min(n, total));
        int[] all = new int[total];
        for (int i = 0; i < total; i++) all[i] = i;
        for (int i = total - 1; i > 0; i--) {
            int j = rnd.nextInt(i + 1);
            int t = all[i];
            all[i] = all[j];
            all[j] = t;
        }
        int[] out = new int[k];
        System.arraycopy(all, 0, out, 0, k);
        return out;
    }

    /** Punct de traseu: centru + raza (blocuri). */
    public static final class Checkpoint {
        public final String world;
        public final double x, y, z, r;

        public Checkpoint(String world, double x, double y, double z, double r) {
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
            this.r = r;
        }

        public boolean hit(String w, double px, double py, double pz) {
            if (world != null && !world.isEmpty() && !world.equals(w)) return false;
            double dx = px - x, dy = py - y, dz = pz - z;
            return dx * dx + dy * dy + dz * dz <= r * r;
        }
    }

    /** Progresul pe un traseu de examen practic: punctele se ating IN ORDINE, in limita de timp. */
    public static final class Route {
        private final List<Checkpoint> pts;
        private final long deadline;
        private int next;

        public Route(List<Checkpoint> pts, long startedAt, long limitMs) {
            this.pts = pts;
            this.deadline = startedAt + limitMs;
        }

        public int next() {
            return next;
        }

        public int total() {
            return pts.size();
        }

        public boolean done() {
            return next >= pts.size();
        }

        public long secondsLeft(long now) {
            return Math.max(0, (deadline - now) / 1000);
        }

        public boolean expired(long now) {
            return !done() && now > deadline;
        }

        /** @return true cand un punct nou a fost atins. */
        public boolean update(String w, double x, double y, double z, long now) {
            if (done() || now > deadline) return false;
            if (pts.get(next).hit(w, x, y, z)) {
                next++;
                return true;
            }
            return false;
        }
    }
}
