package ro.solarstudios.flowcity.bridge.auto;

import java.util.ArrayList;
import java.util.List;

/**
 * Finantare RP prin FLOWCITY PAY: avans, rate egale, dobanda fixa pe rata, scadente la interval fix, penalizare de
 * intarziere si trecere in DEFAULT dupa prea multe rate ratate. Fara Bukkit: ratele se incaseaza prin {@link Debit}.
 */
public final class Financing {
    private Financing() {}

    public static final String ACTIVE = "ACTIVE";
    public static final String LATE = "LATE";
    public static final String PAID = "PAID";
    public static final String DEFAULT = "DEFAULT";

    public static final class Terms {
        public double minDownPct = 10;
        public int minMonths = 3;
        public int maxMonths = 24;
        /** dobanda fixa, procent din suma finantata pentru fiecare rata (transparent, aratata in contract). */
        public double ratePctPerInstallment = 0.8;
        public double lateFeePct = 2;
        public int graceHours = 24;
        public int defaultAfterMissed = 3;
        public long intervalMs = 2L * 24 * 3600 * 1000;
    }

    public static final class Installment {
        public int n;
        public long due;
        public double amount;
        public double fee;
        public String status = "DUE";
        public long paidAt;
        public String tx = "";
        public boolean reminded;
    }

    public static final class Contract {
        public String id;
        public String vuuid;
        public String buyer;
        public String vehicle;
        public double price;
        public double down;
        public double financed;
        public double interest;
        public double total;
        public int months;
        public long created;
        public String status = ACTIVE;
        public int missed;
        public final List<Installment> items = new ArrayList<>();

        public double remaining() {
            double r = 0;
            for (Installment i : items) if (!"PAID".equals(i.status)) r += i.amount + i.fee;
            return AutoRules.round(r);
        }
    }

    public interface Debit {
        /** Incaseaza suma din contul bancar al cumparatorului; false = fonduri insuficiente. Cheia face operatia idempotenta. */
        boolean debit(double amount, String idemKey);
    }

    /** Valideaza avansul si numarul de rate. Intoarce null daca e valid, altfel motivul. */
    public static String check(double price, double down, int months, Terms t) {
        if (price <= 0) return "Pret invalid.";
        if (months < t.minMonths || months > t.maxMonths) return "Numarul de rate trebuie sa fie intre " + t.minMonths + " si " + t.maxMonths + ".";
        double min = AutoRules.round(price * t.minDownPct / 100.0);
        if (down < min) return "Avansul minim este " + min + " lei (" + (int) t.minDownPct + "%).";
        if (down >= price) return "Avansul trebuie sa fie mai mic decat pretul.";
        return null;
    }

    public static Contract create(String id, String vuuid, String buyer, String vehicle, double price, double down, int months, long now, Terms t) {
        Contract c = new Contract();
        c.id = id;
        c.vuuid = vuuid;
        c.buyer = buyer;
        c.vehicle = vehicle;
        c.price = AutoRules.round(price);
        c.down = AutoRules.round(down);
        c.financed = AutoRules.round(c.price - c.down);
        c.months = months;
        c.created = now;
        c.interest = AutoRules.round(c.financed * t.ratePctPerInstallment / 100.0 * months);
        c.total = AutoRules.round(c.financed + c.interest);
        double each = AutoRules.round(c.total / months);
        double left = c.total;
        for (int i = 1; i <= months; i++) {
            Installment in = new Installment();
            in.n = i;
            in.due = now + t.intervalMs * i;
            in.amount = i == months ? AutoRules.round(left) : each;
            left = AutoRules.round(left - in.amount);
            c.items.add(in);
        }
        return c;
    }

    public static final class Event {
        public final String kind; // PAID, LATE, DEFAULT, DONE, REMINDER
        public final int n;
        public final double amount;

        Event(String kind, int n, double amount) {
            this.kind = kind;
            this.n = n;
            this.amount = amount;
        }
    }

    /**
     * Proceseaza un contract la momentul now: incaseaza ratele scadente, aplica penalizarea o singura data dupa perioada de
     * gratie si trece contractul in DEFAULT dupa prea multe rate ratate. Operatia e idempotenta pe cheia "id:n".
     */
    public static List<Event> process(Contract c, long now, Debit d, Terms t) {
        List<Event> ev = new ArrayList<>();
        if (PAID.equals(c.status) || DEFAULT.equals(c.status)) return ev;
        for (Installment in : c.items) {
            if ("PAID".equals(in.status) || in.due > now) continue;
            boolean pastGrace = now >= in.due + t.graceHours * 3600_000L;
            if (pastGrace && in.fee == 0) in.fee = AutoRules.round(in.amount * t.lateFeePct / 100.0);
            double due = AutoRules.round(in.amount + in.fee);
            if (d.debit(due, c.id + ":" + in.n)) {
                in.status = "PAID";
                in.paidAt = now;
                ev.add(new Event("PAID", in.n, due));
            } else if (!"LATE".equals(in.status)) {
                in.status = "LATE";
                c.missed++;
                ev.add(new Event("LATE", in.n, due));
            }
        }
        boolean allPaid = true;
        for (Installment in : c.items) allPaid &= "PAID".equals(in.status);
        if (allPaid) {
            c.status = PAID;
            ev.add(new Event("DONE", c.months, 0));
        } else if (c.missed >= t.defaultAfterMissed && hasOpenLate(c)) {
            c.status = DEFAULT;
            ev.add(new Event("DEFAULT", 0, c.remaining()));
        } else {
            c.status = hasOpenLate(c) ? LATE : ACTIVE;
        }
        return ev;
    }

    private static boolean hasOpenLate(Contract c) {
        for (Installment in : c.items) if ("LATE".equals(in.status)) return true;
        return false;
    }

    /** Vehiculul poate fi vandut/transferat doar cat timp nu are contract nelichidat. */
    public static boolean blocksTransfer(Contract c) {
        return c != null && !PAID.equals(c.status);
    }
}
