package ro.solarstudios.flowcity.notify;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Coada de afisare a notificarilor (fara nicio dependenta de Minecraft, ca sa poata fi testata).
 *
 * <p>Reguli: fiecare pozitie are o capacitate (cate notificari sunt vizibile simultan); celelalte asteapta in coada ordonate
 * dupa prioritate si apoi dupa venire; notificarile identice se unesc (contor), cele cu aceeasi cheie se inlocuiesc; HIGH si
 * CRITICAL pot lua locul uneia mai putin importante; cele ne-importante care asteapta prea mult sunt aruncate (nu mai sunt
 * relevante); pozitiile cu capacitate 1 (TOP, CENTER) nu se suprapun niciodata cu o notificare care iese.
 */
public final class NotifyQueue {
    public static final int LOW = 0;
    public static final int NORMAL = 1;
    public static final int IMPORTANT = 2;
    public static final int HIGH = 3;
    public static final int CRITICAL = 4;

    /** O notificare in coada sau pe ecran. Clasa de desenare o extinde cu starea ei grafica. */
    public static class Item {
        public String cat = "";
        public String pos = "RIGHT";
        public int prio = NORMAL;
        public String title = "";
        public String text = "";
        public String key = "";
        public int cnt = 1;
        public long dur = 4000;
        public long arrived;
        public long shownAt;
        public boolean active;
        public boolean leaving;
        public long leaveAt;

        boolean sameContent(Item o) {
            return cat.equals(o.cat) && title.equals(o.title) && text.equals(o.text) && pos.equals(o.pos);
        }
    }

    private final Map<String, Integer> capacity = new HashMap<>();
    private final List<Item> pending = new ArrayList<>();
    private final List<Item> active = new ArrayList<>();
    private final long maxWaitMs;
    private final long exitMs;
    private final int maxPending;
    private int dropped;

    public NotifyQueue(long maxWaitMs, long exitMs, int maxPending) {
        this.maxWaitMs = maxWaitMs;
        this.exitMs = exitMs;
        this.maxPending = maxPending;
        capacity.put("TOP", 1);
        capacity.put("RIGHT", 4);
        capacity.put("LEFT", 3);
        capacity.put("CENTER", 1);
        capacity.put("COMPACT", 2);
    }

    public void setCapacity(String pos, int n) {
        capacity.put(pos, Math.max(1, n));
    }

    private int cap(String pos) {
        Integer c = capacity.get(pos);
        return c == null ? 3 : c;
    }

    /** Adauga o notificare: o uneste cu una identica / o inlocuieste pe cea cu aceeasi cheie / o pune in coada. */
    public void offer(Item it, long now) {
        it.arrived = now;
        if (it.key != null && !it.key.isEmpty()) {
            for (Item o : all()) {
                if (it.key.equals(o.key) && !o.leaving) {
                    o.cat = it.cat;
                    o.title = it.title;
                    o.text = it.text;
                    o.prio = it.prio;
                    o.dur = it.dur;
                    o.cnt = it.cnt;
                    if (o.active) o.shownAt = now;
                    return;
                }
            }
        }
        for (Item o : all()) {
            if (!o.leaving && o.sameContent(it)) {
                o.cnt += Math.max(1, it.cnt);
                if (o.active) o.shownAt = now;
                return;
            }
        }
        pending.add(it);
        while (pending.size() > maxPending) {
            Item worst = null;
            for (Item p : pending) {
                if (p == it) continue;
                if (worst == null || p.prio < worst.prio || (p.prio == worst.prio && p.arrived < worst.arrived)) worst = p;
            }
            if (worst == null || worst.prio > it.prio) {
                pending.remove(it);
            } else {
                pending.remove(worst);
            }
            dropped++;
        }
    }

    /** Seteaza contorul unei notificari identice deja in coada/pe ecran (actualizare de la server). Intoarce false daca nu exista. */
    public boolean setCount(Item probe, int cnt, long now) {
        for (Item o : all()) {
            if (!o.leaving && o.sameContent(probe)) {
                o.cnt = Math.max(1, cnt);
                if (o.active) o.shownAt = now;
                return true;
            }
        }
        return false;
    }

    private List<Item> all() {
        List<Item> l = new ArrayList<>(active);
        l.addAll(pending);
        return l;
    }

    /** Actualizeaza coada: expira, aduce din asteptare, face loc celor mai importante. */
    public void update(long now) {
        for (Iterator<Item> it = active.iterator(); it.hasNext(); ) {
            Item i = it.next();
            if (!i.leaving && now - i.shownAt >= i.dur) {
                i.leaving = true;
                i.leaveAt = now;
            }
            if (i.leaving && now - i.leaveAt >= exitMs) it.remove();
        }
        for (Iterator<Item> it = pending.iterator(); it.hasNext(); ) {
            Item p = it.next();
            if (p.prio < IMPORTANT && now - p.arrived > maxWaitMs) {
                it.remove();
                dropped++;
            }
        }
        // ordine de promovare: prioritate descrescatoare, apoi ordinea sosirii
        List<Item> order = new ArrayList<>(pending);
        order.sort((a, b) -> a.prio != b.prio ? Integer.compare(b.prio, a.prio) : Long.compare(a.arrived, b.arrived));
        for (Item p : order) {
            int cap = cap(p.pos);
            boolean single = cap == 1;
            int used = 0;
            Item weakest = null;
            for (Item a : active) {
                if (!a.pos.equals(p.pos)) continue;
                if (a.leaving && !single) continue; // cele care ies nu mai ocupa un loc, decat in pozitiile cu un singur loc
                used++;
                if (!a.leaving && (weakest == null || a.prio < weakest.prio || (a.prio == weakest.prio && a.shownAt < weakest.shownAt))) weakest = a;
            }
            if (used < cap) {
                promote(p, now);
            } else if (p.prio >= HIGH && weakest != null && weakest.prio < p.prio) {
                weakest.leaving = true;
                weakest.leaveAt = now;
                if (!single) promote(p, now); // in pozitiile cu un singur loc asteptam sa iasa cea veche
            }
        }
    }

    private void promote(Item p, long now) {
        pending.remove(p);
        p.active = true;
        p.shownAt = now;
        active.add(p);
    }

    /** Notificarile vizibile (inclusiv cele care ies) de pe o pozitie, in ordinea aparitiei. */
    public List<Item> active(String pos) {
        List<Item> out = new ArrayList<>();
        for (Item a : active) if (a.pos.equals(pos)) out.add(a);
        return out;
    }

    public List<Item> pending() {
        return new ArrayList<>(pending);
    }

    public int activeCount() {
        return active.size();
    }

    public int dropped() {
        return dropped;
    }

    /** Inchide imediat toate notificarile de pe o pozitie (ex. tasta de inchidere pentru centru). */
    public void dismiss(String pos, long now) {
        for (Item a : active) {
            if (a.pos.equals(pos) && !a.leaving) {
                a.leaving = true;
                a.leaveAt = now;
            }
        }
    }

    public void clear() {
        pending.clear();
        active.clear();
    }
}
