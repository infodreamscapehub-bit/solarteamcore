package ro.solarstudios.flowcity.bridge.medical;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Reguli pure ale sistemului medical (fara Bukkit): grupe de sange, pauza dintre donari, programari. Testabile. */
public final class MedicalRules {
    private MedicalRules() {}

    public static final List<String> BLOOD = Arrays.asList("O-", "O+", "A-", "A+", "B-", "B+", "AB-", "AB+");

    /** Normalizeaza "0+", "o+", "ab-" etc. la forma standard; null daca nu e o grupa valida. */
    public static String blood(String s) {
        if (s == null) return null;
        String t = s.trim().toUpperCase(Locale.ROOT).replace('0', 'O');
        return BLOOD.contains(t) ? t : null;
    }

    /** Compatibilitate transfuzie de hematii: poate donorul sa dea primitorului? */
    public static boolean canDonateTo(String donor, String recipient) {
        String d = blood(donor);
        String r = blood(recipient);
        if (d == null || r == null) return false;
        boolean dPos = d.endsWith("+");
        boolean rPos = r.endsWith("+");
        if (dPos && !rPos) return false;
        String dg = d.substring(0, d.length() - 1);
        String rg = r.substring(0, r.length() - 1);
        if (dg.equals("O")) return true;
        if (rg.equals("AB")) return true;
        return dg.equals(rg);
    }

    /** Grupele ale caror hematii pot fi date unui primitor (pentru stocul de urgenta). */
    public static List<String> donorsFor(String recipient) {
        List<String> out = new ArrayList<>();
        for (String d : BLOOD) if (canDonateTo(d, recipient)) out.add(d);
        return out;
    }

    /** Milisecunde ramase pana la urmatoarea donare permisa (0 = poate dona acum). */
    public static long cooldownLeft(long lastMs, long nowMs, double hours) {
        if (lastMs <= 0 || hours <= 0) return 0;
        long until = lastMs + (long) (hours * 3_600_000L);
        return Math.max(0, until - nowMs);
    }

    public static boolean within(double dx, double dy, double dz, double radius) {
        return dx * dx + dy * dy + dz * dz <= radius * radius;
    }

    /**
     * Sloturile de programare viitoare: din {@code step} in {@code step} minute, intre orele {@code startHour} si
     * {@code endHour} ale fiecarei zile (ora serverului), cel putin {@code leadMin} minute de acum. {@code taken} are numarul
     * de programari active pe fiecare slot; sloturile pline ({@code >= capacity}) sunt sarite.
     */
    public static List<Long> slots(long nowMs, int startHour, int endHour, int stepMin, int count, int leadMin,
                                   ZoneId zone, Map<Long, Integer> taken, int capacity) {
        List<Long> out = new ArrayList<>();
        int step = Math.max(5, stepMin);
        int sh = Math.max(0, Math.min(23, startHour));
        int eh = Math.max(sh + 1, Math.min(24, endHour));
        ZonedDateTime day = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate().atStartOfDay(zone);
        long minStart = nowMs + leadMin * 60_000L;
        for (int d = 0; d < 14 && out.size() < count; d++) {
            ZonedDateTime base = day.plusDays(d);
            for (int m = sh * 60; m < eh * 60 && out.size() < count; m += step) {
                long t = base.plusMinutes(m).toInstant().toEpochMilli();
                if (t < minStart) continue;
                Integer n = taken == null ? null : taken.get(t);
                if (n != null && n >= capacity) continue;
                out.add(t);
            }
        }
        return out;
    }

    public static String clean(String s, int max) {
        if (s == null) return "";
        String t = s.replaceAll("[\\p{Cntrl}§]", "").trim();
        return t.length() > max ? t.substring(0, max) : t;
    }

    /** Stare valida pentru o programare. */
    public static boolean apptStatus(String s) {
        return "pending".equals(s) || "confirmed".equals(s) || "done".equals(s) || "cancelled".equals(s) || "noshow".equals(s);
    }

    /** Stari valide pentru un apel de urgenta, in ordinea in care evolueaza. */
    public static final List<String> CALL_FLOW = Arrays.asList("deschis", "alocat", "in drum", "la fata locului", "inchis");

    public static boolean callStatus(String s) {
        return CALL_FLOW.contains(s);
    }

    /** Tipuri de interventie (id, eticheta, prioritate implicita 1-3, text implicit). Doar gameplay fictiv de Roleplay. */
    public static final String[][] KINDS = {
        {"general", "Urgenta", "2", ""},
        {"rutier", "Accident rutier", "2", "Accident rutier pe drum, ninsoare"},
        {"gheata", "Accident pe gheata", "2", "Persoana cazuta pe gheata"},
        {"zapada", "Cazut in zapada", "2", "Persoana cazuta in zapada"},
        {"blocat", "Blocat in zona izolata", "3", "Persoana blocata intr-o zona izolata"},
        {"montan", "Accident montan", "3", "Accident in zona montana"},
        {"transport", "Transport medical", "1", "Transport medical programat"},
        {"ambulanta", "Solicitare ambulanta", "2", "Solicitare de ambulanta"},
    };

    /** Id valid de tip de interventie; "general" daca nu e recunoscut. */
    public static String kind(String s) {
        if (s != null) for (String[] k : KINDS) if (k[0].equals(s)) return k[0];
        return "general";
    }

    public static String kindLabel(String id) {
        for (String[] k : KINDS) if (k[0].equals(id)) return k[1];
        return KINDS[0][1];
    }

    /** Prioritatea ceruta (1-3), sau cea implicita a tipului daca nu s-a cerut una valida. */
    public static int priority(String kind, int requested) {
        if (requested >= 1 && requested <= 3) return requested;
        for (String[] k : KINDS) if (k[0].equals(kind)) return Integer.parseInt(k[2]);
        return 2;
    }

    /** Textul apelului: cel scris de jucator, altfel cel implicit al tipului (gol pentru "general"). */
    public static String callText(String kind, String typed) {
        String t = clean(typed, 200);
        if (!t.isEmpty()) return t;
        for (String[] k : KINDS) if (k[0].equals(kind)) return k[3];
        return "";
    }
}
