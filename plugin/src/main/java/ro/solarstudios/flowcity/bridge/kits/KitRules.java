package ro.solarstudios.flowcity.bridge.kits;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

/** Regulile pure ale kiturilor (acces, cooldown, spatiu): testabile fara server. */
public final class KitRules {
    private KitRules() {}

    /** Cine incearca sa revendice: datele sunt citite de server, niciodata de la client. */
    public static final class Subject {
        public UUID uuid;
        public String name = "";
        public Predicate<String> perm = p -> false;
        /** Jobul FlowCity Jobs curent (gol = fara job). */
        public String job = "";
        public int jobLevel;
        /** Gradul MDT (0 = nu e ofiter). */
        public int rank;
        public boolean hasId = true;
    }

    /** null = are acces; altfel motivul (afisat jucatorului). */
    public static String denied(KitDef d, Subject s) {
        if (!d.uuids.isEmpty()) {
            boolean ok = false;
            for (String u : d.uuids) if (s.uuid != null && u.equalsIgnoreCase(s.uuid.toString())) ok = true;
            if (!ok) return "Kit rezervat unor jucători autorizați.";
        }
        if (d.requireId && !s.hasId) return "Ai nevoie de un ID FlowCity (intră pe server cu personajul tău).";
        if (!d.permission.isEmpty() && !s.perm.test(d.permission)) return "Nu ai permisiunea necesară pentru acest kit.";
        if (!d.jobs.isEmpty()) {
            boolean ok = false;
            for (String j : d.jobs) if (j.equalsIgnoreCase(s.job)) ok = true;
            if (!ok) return "Necesită jobul: " + String.join(" / ", d.jobs) + ".";
        }
        if (d.minLevel > 0 && s.jobLevel < d.minLevel) return "Necesită nivel profesional " + d.minLevel + "+.";
        if (d.maxLevel > 0 && s.jobLevel > d.maxLevel) return "Rezervat nivelurilor profesionale până la " + d.maxLevel + ".";
        if (d.rankMin > 0 || d.rankMax > 0) {
            if (s.rank <= 0) return "Rezervat membrilor departamentului (ofițeri MDT).";
            if (d.rankMin > 0 && s.rank < d.rankMin) return "Gradul tău MDT e prea mic pentru acest kit.";
            if (d.rankMax > 0 && s.rank > d.rankMax) return "Acest kit e pentru grade mai mici; ai kitul gradului tău.";
        }
        return null;
    }

    /** Momentul (ms, ceasul serverului) de la care kitul poate fi revendicat din nou; 0 = disponibil acum, Long.MAX_VALUE = niciodata. */
    public static long nextAvailable(KitDef d, long lastMs, ZoneId zone) {
        if (lastMs <= 0) return 0;
        switch (d.cd) {
            case ONCE:
                return Long.MAX_VALUE;
            case DAILY: {
                ZonedDateTime l = Instant.ofEpochMilli(lastMs).atZone(zone);
                ZonedDateTime c = l.toLocalDate().atTime(d.resetHour, 0).atZone(zone);
                if (!c.isAfter(l)) c = l.toLocalDate().plusDays(1).atTime(d.resetHour, 0).atZone(zone);
                return c.toInstant().toEpochMilli();
            }
            case WEEKLY: {
                ZonedDateTime l = Instant.ofEpochMilli(lastMs).atZone(zone);
                ZonedDateTime c = l.toLocalDate().with(TemporalAdjusters.nextOrSame(DayOfWeek.of(d.weekday))).atTime(d.resetHour, 0).atZone(zone);
                if (!c.isAfter(l)) c = c.plusWeeks(1);
                return c.toInstant().toEpochMilli();
            }
            case HOURS:
            default:
                return lastMs + Math.max(1, d.hours) * 3_600_000L;
        }
    }

    /** Milisecunde ramase pana la urmatoarea revendicare (0 = acum; Long.MAX_VALUE = niciodata). */
    public static long remaining(KitDef d, long lastMs, long nowMs, ZoneId zone) {
        long next = nextAvailable(d, lastMs, zone);
        if (next == 0) return 0;
        if (next == Long.MAX_VALUE) return Long.MAX_VALUE;
        return Math.max(0, next - nowMs);
    }

    /** Sloturi de inventar necesare pentru o lista de stive {numar, maximPeStiva}. */
    public static int slotsNeeded(List<int[]> stacks) {
        int n = 0;
        for (int[] s : stacks) {
            int max = Math.max(1, s[1]);
            n += (Math.max(0, s[0]) + max - 1) / max;
        }
        return n;
    }

    public static String format(long ms) {
        if (ms == Long.MAX_VALUE) return "o singură dată";
        long s = Math.max(0, ms / 1000);
        long d = s / 86400;
        long h = (s % 86400) / 3600;
        long m = (s % 3600) / 60;
        if (d > 0) return d + "z " + h + "h";
        if (h > 0) return h + "h " + m + "m";
        if (m > 0) return m + "m " + (s % 60) + "s";
        return s + "s";
    }
}
