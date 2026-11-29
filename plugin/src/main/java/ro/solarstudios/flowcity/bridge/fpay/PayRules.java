package ro.solarstudios.flowcity.bridge.fpay;

import java.security.SecureRandom;
import java.util.Locale;

/** Regulile FLOWCITY PAY, pure (fara Bukkit): sume, limite, carduri, facturi, dobanda. Testate in PayRulesTest. */
public final class PayRules {
    private static final SecureRandom RND = new SecureRandom();

    private PayRules() {}

    public static final String BILL_UNPAID = "UNPAID";
    public static final String BILL_PAID = "PAID";
    public static final String BILL_OVERDUE = "OVERDUE";
    public static final String BILL_CANCELLED = "CANCELLED";

    public static double round(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    /** Suma valida: finita, > 0, max 2 zecimale reale, sub plafon. Intoarce null daca e ok, altfel mesajul. */
    public static String checkAmount(double amount, double max) {
        if (Double.isNaN(amount) || Double.isInfinite(amount)) return "Suma invalida.";
        if (amount < 0.01) return "Suma minima este 0.01.";
        if (Math.abs(amount * 100 - Math.rint(amount * 100)) > 1e-6) return "Suma poate avea cel mult 2 zecimale.";
        if (amount > max) return "Suma depaseste limita de " + fmt(max) + ".";
        return null;
    }

    public static String fmt(double v) {
        return String.format(Locale.ROOT, "%,.2f", v);
    }

    /** Limite: intoarce null daca tranzactia incape, altfel motivul. spentToday = deja cheltuit azi (fara aceasta suma). */
    public static String checkLimits(double amount, double perTx, double daily, double spentToday) {
        if (perTx > 0 && amount > perTx + 1e-9) return "Depaseste limita per tranzactie (" + fmt(perTx) + ").";
        if (daily > 0 && spentToday + amount > daily + 1e-9) return "Depaseste limita zilnica (" + fmt(daily) + ").";
        return null;
    }

    /** Transferurile mari cer o confirmare suplimentara. */
    public static boolean needsExtraConfirm(double amount, double threshold) {
        return threshold > 0 && amount >= threshold;
    }

    // ------------------------------------------------------------------ PIN: blocare dupa incercari esuate

    public static boolean pinLocked(long now, long lockUntil) {
        return now < lockUntil;
    }

    /** Dupa o incercare esuata: intoarce momentul pana la care PIN-ul e blocat (0 = nu inca). */
    public static long lockAfterFail(int fails, int maxFails, long now, long lockMs) {
        return fails >= maxFails ? now + lockMs : 0L;
    }

    // ------------------------------------------------------------------ carduri

    public static final String[] CARD_TYPES = {"PRINCIPAL", "SECUNDAR", "PREMIUM", "VIRTUAL"};

    public static boolean validCardType(String t) {
        for (String s : CARD_TYPES) if (s.equals(t)) return true;
        return false;
    }

    /** Numar de card 16 cifre cu prefix FlowCity (9) si cifra de control Luhn. */
    public static String newCardNumber() {
        StringBuilder sb = new StringBuilder("9");
        for (int i = 0; i < 14; i++) sb.append(RND.nextInt(10));
        sb.append(luhnDigit(sb.toString()));
        return sb.toString();
    }

    public static int luhnDigit(String body) {
        int sum = 0;
        boolean dbl = true;
        for (int i = body.length() - 1; i >= 0; i--) {
            int d = body.charAt(i) - '0';
            if (dbl) {
                d *= 2;
                if (d > 9) d -= 9;
            }
            sum += d;
            dbl = !dbl;
        }
        return (10 - sum % 10) % 10;
    }

    public static boolean luhnValid(String num) {
        if (num == null || num.length() < 2) return false;
        return luhnDigit(num.substring(0, num.length() - 1)) == num.charAt(num.length() - 1) - '0';
    }

    /** Numar mascat: niciodata cel complet pe client. */
    public static String mask(String num) {
        if (num == null || num.length() < 4) return "**** **** **** ****";
        return "**** **** **** " + num.substring(num.length() - 4);
    }

    /** Cardul poate plati doar daca e ACTIVE si neexpirat. */
    public static boolean cardUsable(String status, long expiryMs, long now) {
        return "ACTIVE".equals(status) && now < expiryMs;
    }

    // ------------------------------------------------------------------ facturi

    /** Statusul efectiv: UNPAID devine OVERDUE dupa scadenta; PAID/CANCELLED raman. */
    public static String billStatus(String stored, long dueMs, long now) {
        if (BILL_PAID.equals(stored) || BILL_CANCELLED.equals(stored)) return stored;
        return now > dueMs ? BILL_OVERDUE : BILL_UNPAID;
    }

    public static boolean billPayable(String status) {
        return BILL_UNPAID.equals(status) || BILL_OVERDUE.equals(status);
    }

    // ------------------------------------------------------------------ cereri de bani

    public static boolean requestOpen(String status) {
        return "PENDING".equals(status) || "POSTPONED".equals(status);
    }

    // ------------------------------------------------------------------ economii

    /** Dobanda compusa pe un numar intreg de perioade, rotunjita la 2 zecimale (rata = fractie pe perioada, ex. 0.005). */
    public static double interest(double principal, double ratePerPeriod, int periods) {
        if (principal <= 0 || ratePerPeriod <= 0 || periods <= 0) return 0;
        double v = principal;
        for (int i = 0; i < periods; i++) v += round(v * ratePerPeriod);
        return round(v - principal);
    }

    /** Cate perioade intregi au trecut de la ultima acordare. */
    public static int periodsElapsed(long last, long now, long periodMs) {
        if (periodMs <= 0 || now <= last) return 0;
        return (int) Math.min(1000, (now - last) / periodMs);
    }

    // ------------------------------------------------------------------ plati recurente

    public static long nextRun(long from, int everyDays) {
        return from + Math.max(1, everyDays) * 86_400_000L;
    }

    // ------------------------------------------------------------------ statistici

    /** Inceputul ferestrei pentru perioada ("24h","7d","30d","season") in ms; custom se transmite direct. */
    public static long periodStart(String period, long now, long seasonStart) {
        switch (period == null ? "" : period) {
            case "24h": return now - 86_400_000L;
            case "7d": return now - 7 * 86_400_000L;
            case "season": return seasonStart > 0 ? seasonStart : now - 30 * 86_400_000L;
            default: return now - 30 * 86_400_000L;
        }
    }

    /** Un cod public (QR / cod de plata) opac: nu contine UUID-ul. */
    public static String newToken() {
        String a = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        StringBuilder sb = new StringBuilder("FCP-");
        for (int i = 0; i < 10; i++) sb.append(a.charAt(RND.nextInt(a.length())));
        return sb.toString();
    }

    public static boolean validToken(String t) {
        return t != null && t.matches("FCP-[A-Z2-9]{10}");
    }
}
