package ro.solarstudios.flowcity.bridge.police;

/** Reguli pure (fara Bukkit) pentru bodycam: baterie, stocare, retentie, validare raport client. */
public final class PoliceRules {
    private PoliceRules() {}

    /**
     * Noul nivel al bateriei (0..100). In inregistrare scade cu 100/drainMinutes pe minut; in repaus creste cu 100/chargeMinutes pe minut.
     * Valorile invalide (timp negativ, durate &lt;= 0) lasa nivelul neschimbat.
     */
    public static double battery(double level, long elapsedMs, boolean recording, double drainMinutes, double chargeMinutes) {
        double l = Math.max(0, Math.min(100, level));
        if (elapsedMs <= 0) return l;
        double min = elapsedMs / 60000.0;
        double per = recording ? drainMinutes : chargeMinutes;
        if (per <= 0) return l;
        double delta = 100.0 / per * min;
        return Math.max(0, Math.min(100, recording ? l - delta : l + delta));
    }

    /** Minute de inregistrare ramase pentru nivelul dat. */
    public static long minutesLeft(double level, double drainMinutes) {
        if (drainMinutes <= 0) return 0;
        return Math.round(Math.max(0, level) / 100.0 * drainMinutes);
    }

    /** Stocarea e plina cand suma fisierelor depaseste limita (limita &lt;= 0 inseamna nelimitat). */
    public static boolean storageFull(long usedBytes, long limitBytes) {
        return limitBytes > 0 && usedBytes >= limitBytes;
    }

    /** Expirat dupa retentie; retentia &lt;= 0 inseamna ca nu expira niciodata. Dovezile atasate la dosar nu expira (verificat de apelant). */
    public static boolean expired(long endTs, long nowTs, int retentionDays) {
        if (retentionDays <= 0 || endTs <= 0) return false;
        return nowTs - endTs > retentionDays * 86_400_000L;
    }

    /** Valideaza un raport "rec.done" de la client: valori in intervale rezonabile si SHA-256 hex corect. */
    public static String validateReport(String status, long bytes, long frames, long ms, String sha) {
        if (!("COMPLETE".equals(status) || "EMPTY".equals(status) || "FAILED".equals(status))) return "status invalid";
        if ("FAILED".equals(status)) return null;
        if (bytes < 0 || frames < 0 || ms < 0 || ms > 24L * 3600_000L) return "valori invalide";
        if (bytes > 8L * 1024 * 1024 * 1024) return "fisier prea mare";
        if (sha == null || !sha.matches("[0-9a-f]{64}")) return "hash invalid";
        return null;
    }
}
