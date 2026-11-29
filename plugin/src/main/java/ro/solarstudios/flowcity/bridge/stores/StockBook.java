package ro.solarstudios.flowcity.bridge.stores;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Stocul unui magazin, concurent-sigur: cantitatea disponibila = in stoc - rezervat. O comanda rezerva TOATE liniile deodata (totul sau nimic),
 * apoi confirma (dupa plata) sau elibereaza (plata esuata). Stocul nu coboara niciodata sub 0, o rezervare se poate confirma o singura data
 * (fara dublare), iar fiecare miscare intra in istoric cu pretul de achizitie/vanzare. qty &lt; 0 = stoc nelimitat (magazin de sistem).
 */
public final class StockBook {
    public static final int UNLIMITED = -1;

    public static final class Entry {
        public final String product;
        public int qty;
        int reserved;
        public double buyPrice;
        public double sellPrice;
        public int minStock;

        Entry(String product, int qty, double buyPrice, double sellPrice) {
            this.product = product;
            this.qty = qty;
            this.buyPrice = buyPrice;
            this.sellPrice = sellPrice;
        }

        public boolean unlimited() {
            return qty < 0;
        }

        public int available() {
            return unlimited() ? Integer.MAX_VALUE : Math.max(0, qty - reserved);
        }
    }

    public static final class Move {
        public final long at;
        public final String kind; // SALE | RESTOCK | ADJUST | PRICE
        public final String product;
        public final int delta;
        public final double unit;
        public final String by;

        Move(long at, String kind, String product, int delta, double unit, String by) {
            this.at = at;
            this.kind = kind;
            this.product = product;
            this.delta = delta;
            this.unit = unit;
            this.by = by == null ? "sistem" : by;
        }
    }

    /** Rezervare: jetoane care se confirma/elibereaza o singura data. */
    public static final class Reservation {
        final Map<String, Integer> lines;
        boolean done;

        Reservation(Map<String, Integer> lines) {
            this.lines = lines;
        }

        public Map<String, Integer> lines() {
            return lines;
        }
    }

    private final Map<String, Entry> items = new LinkedHashMap<>();
    private final List<Move> history = new ArrayList<>();
    private static final int MAX_HISTORY = 2000;

    public synchronized void define(String product, int qty, double buyPrice, double sellPrice, int minStock) {
        Entry e = items.get(product);
        if (e == null) {
            e = new Entry(product, qty, buyPrice, sellPrice);
            items.put(product, e);
        } else {
            e.buyPrice = buyPrice;
            e.sellPrice = sellPrice;
        }
        e.minStock = minStock;
    }

    public synchronized Entry entry(String product) {
        return items.get(product);
    }

    public synchronized int available(String product) {
        Entry e = items.get(product);
        return e == null ? 0 : e.available();
    }

    public synchronized List<Entry> entries() {
        return new ArrayList<>(items.values());
    }

    public synchronized List<Move> history() {
        return new ArrayList<>(history);
    }

    private void log(long now, String kind, String product, int delta, double unit, String by) {
        history.add(new Move(now, kind, product, delta, unit, by));
        if (history.size() > MAX_HISTORY) history.subList(0, history.size() - MAX_HISTORY).clear();
    }

    /** Rezerva liniile; daca ORICARE nu e disponibila, nu se rezerva nimic. Cantitatile trebuie sa fie pozitive. */
    public synchronized Reservation reserve(Map<String, Integer> want) {
        if (want == null || want.isEmpty()) return null;
        for (Map.Entry<String, Integer> w : want.entrySet()) {
            Entry e = items.get(w.getKey());
            if (e == null || w.getValue() == null || w.getValue() <= 0 || e.available() < w.getValue()) return null;
        }
        Map<String, Integer> copy = new HashMap<>(want);
        for (Map.Entry<String, Integer> w : copy.entrySet()) {
            Entry e = items.get(w.getKey());
            if (!e.unlimited()) e.reserved += w.getValue();
        }
        return new Reservation(copy);
    }

    /** Dupa plata: scade din stoc si inregistreaza vanzarea. Prima confirmare reuseste, urmatoarele nu fac nimic. */
    public synchronized boolean commit(Reservation r, long now, String by) {
        if (r == null || r.done) return false;
        r.done = true;
        for (Map.Entry<String, Integer> w : r.lines.entrySet()) {
            Entry e = items.get(w.getKey());
            if (e == null) continue;
            if (!e.unlimited()) {
                e.reserved = Math.max(0, e.reserved - w.getValue());
                e.qty = Math.max(0, e.qty - w.getValue());
            }
            log(now, "SALE", e.product, -w.getValue(), e.sellPrice, by);
        }
        return true;
    }

    /** Plata a esuat / livrarea nu s-a putut face: stocul rezervat se elibereaza (o singura data). */
    public synchronized boolean release(Reservation r) {
        if (r == null || r.done) return false;
        r.done = true;
        for (Map.Entry<String, Integer> w : r.lines.entrySet()) {
            Entry e = items.get(w.getKey());
            if (e != null && !e.unlimited()) e.reserved = Math.max(0, e.reserved - w.getValue());
        }
        return true;
    }

    /** Reaprovizionare la un pret de achizitie; intoarce noul stoc sau -1 daca invalid. Pretul de achizitie memorat = ultimul pret platit. */
    public synchronized int restock(String product, int n, double unitCost, long now, String by) {
        Entry e = items.get(product);
        if (e == null || n <= 0 || n > 100000 || unitCost < 0) return -1;
        if (e.unlimited()) return -1;
        e.qty += n;
        e.buyPrice = unitCost;
        log(now, "RESTOCK", product, n, unitCost, by);
        return e.qty;
    }

    /** Corectie manuala (admin): seteaza stocul exact (>= rezervat). -1 = nelimitat. */
    public synchronized boolean setQty(String product, int qty, long now, String by) {
        Entry e = items.get(product);
        if (e == null || qty < -1 || qty > 1_000_000) return false;
        if (qty >= 0 && qty < e.reserved) return false;
        int before = e.qty;
        e.qty = qty;
        log(now, "ADJUST", product, qty < 0 ? 0 : qty - Math.max(0, before), 0, by);
        return true;
    }

    public synchronized boolean setSellPrice(String product, double price, long now, String by) {
        Entry e = items.get(product);
        if (e == null || !(price > 0) || price > 10_000_000d) return false;
        e.sellPrice = Math.round(price * 100.0) / 100.0;
        log(now, "PRICE", product, 0, e.sellPrice, by);
        return true;
    }

    public synchronized List<Entry> low() {
        List<Entry> out = new ArrayList<>();
        for (Entry e : items.values()) if (!e.unlimited() && e.qty <= e.minStock) out.add(e);
        return out;
    }
}
