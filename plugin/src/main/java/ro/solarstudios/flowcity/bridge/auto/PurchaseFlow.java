package ro.solarstudios.flowcity.bridge.auto;

import java.util.HashSet;
import java.util.Set;

/**
 * Achizitia atomica: stoc -> plata -> livrare (masina in garaj) -> inregistrare. Daca orice pas esueaza, pasii facuti se
 * anuleaza in ordine inversa (livrarea, banii, stocul), deci nu exista bani luati fara masina si nici masina fara bani.
 * O cheie de idempotenta (id de comanda) opreste dublarea (dublu-click, retrimitere de pachet).
 * Clasa nu stie de Bukkit sau de mod: tot ce e lateral intra prin {@link Ports}, ca regulile sa poata fi testate.
 */
public final class PurchaseFlow {
    public interface Ports {
        /** true daca aceasta cheie a fost deja dusa la capat. */
        boolean idemDone(String key);

        boolean reserveStock(String showroom, String vehicle);

        void releaseStock(String showroom, String vehicle);

        /** Ia banii (cash/card/avans). false = fonduri insuficiente sau refuzat. */
        boolean charge(double amount, String method);

        void refund(double amount, String method);

        /** Creeaza masina in garajul cumparatorului. false = nu s-a putut. */
        boolean deliver();

        /** Scoate masina creata (best effort) cand un pas ulterior esueaza. */
        void rollbackDelivery();

        /** Scrie inregistrarea de achizitie (proprietar, istoric, contract). Poate arunca exceptie. */
        void record();
    }

    public static final class Result {
        public final boolean ok;
        public final boolean duplicate;
        public final String code;
        public final String msg;

        Result(boolean ok, boolean duplicate, String code, String msg) {
            this.ok = ok;
            this.duplicate = duplicate;
            this.code = code;
            this.msg = msg;
        }
    }

    private static final Set<String> IN_FLIGHT = new HashSet<>();

    public static Result run(String idemKey, String showroom, String vehicle, double charge, String method, Ports p) {
        synchronized (IN_FLIGHT) {
            if (!IN_FLIGHT.add(idemKey)) return new Result(false, true, "BUSY", "Comanda e deja in lucru.");
        }
        try {
            if (p.idemDone(idemKey)) return new Result(true, true, "DONE", "Comanda a fost deja procesata.");
            if (!p.reserveStock(showroom, vehicle)) return new Result(false, false, "STOCK", "Stoc epuizat.");
            boolean charged = false;
            if (charge > 0) {
                if (!p.charge(charge, method)) {
                    p.releaseStock(showroom, vehicle);
                    return new Result(false, false, "FUNDS", "Plata a fost refuzata (fonduri insuficiente).");
                }
                charged = true;
            }
            boolean delivered = false;
            try {
                delivered = p.deliver();
                if (!delivered) throw new IllegalStateException("livrare esuata");
                p.record();
                return new Result(true, false, "OK", "Achizitie finalizata.");
            } catch (RuntimeException ex) {
                if (delivered) {
                    try {
                        p.rollbackDelivery();
                    } catch (RuntimeException ignored) {
                        // best effort: banii se returneaza oricum
                    }
                }
                if (charged) p.refund(charge, method);
                p.releaseStock(showroom, vehicle);
                return new Result(false, false, "FAIL", "Achizitia nu a putut fi finalizata. Banii au fost returnati.");
            }
        } finally {
            synchronized (IN_FLIGHT) {
                IN_FLIGHT.remove(idemKey);
            }
        }
    }
}
