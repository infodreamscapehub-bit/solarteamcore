package ro.solarstudios.flowcity.bridge.eadmin;

import java.util.ArrayList;
import java.util.List;
import ro.solarstudios.flowcity.bridge.eadmin.AnnounceRules.Prio;

/**
 * Coada anunturilor LIVE (fara Bukkit): un singur anunt activ pe ecran, restul asteapta in ordinea prioritatii.
 * Un anunt URGENT trece imediat in fata celui activ, care se intoarce primul in coada cu timpul ramas. Serverul e autoritatea:
 * clientii afiseaza doar ce li se trimite.
 */
public final class LiveQueue {
    /** Un anunt in coada sau activ. */
    public static final class Item {
        public final long id;
        public final Prio prio;
        public final int secs;
        public final long seq;
        public long endsAt;

        Item(long id, Prio prio, int secs, long seq) {
            this.id = id;
            this.prio = prio;
            this.secs = secs;
            this.seq = seq;
        }
    }

    /** Ce trebuie facut dupa o operatie: afiseaza anuntul {@code show} (cu {@code secs} secunde ramase) si/sau opreste ecranele. */
    public static final class Step {
        public Item show;
        public int secsLeft;
        public boolean stopScreens;
    }

    private final List<Item> queue = new ArrayList<Item>();
    private Item active;
    private final int max;
    private long seq;

    public LiveQueue(int max) {
        this.max = Math.max(1, max);
    }

    public Item active() {
        return active;
    }

    public int queued() {
        return queue.size();
    }

    public List<Item> snapshot() {
        return new ArrayList<Item>(queue);
    }

    /** Intra un anunt nou. Intoarce null daca coada e plina (anuntul se refuza), altfel ce trebuie difuzat acum (poate nimic). */
    public Step submit(long id, Prio prio, int secs, long now) {
        Step st = new Step();
        if (active != null && queue.size() >= max && prio != Prio.URGENT) return null;
        Item it = new Item(id, prio, secs, ++seq);
        if (active == null) {
            start(it, now, st);
            return st;
        }
        if (prio == Prio.URGENT && active.prio != Prio.URGENT) {
            Item old = active;
            int left = (int) Math.max(3, (old.endsAt - now + 999) / 1000);
            Item back = new Item(old.id, old.prio, left, 0);
            queue.add(0, back);
            start(it, now, st);
            return st;
        }
        queue.add(it);
        sort();
        return st;
    }

    /** Apelat din secunda in secunda: cand anuntul activ expira, il scoate si porneste urmatorul. */
    public Step tick(long now) {
        Step st = new Step();
        if (active != null && now >= active.endsAt) {
            active = null;
            if (queue.isEmpty()) {
                st.stopScreens = true;
                return st;
            }
            start(queue.remove(0), now, st);
        } else if (active == null && !queue.isEmpty()) {
            start(queue.remove(0), now, st);
        }
        return st;
    }

    /** Opreste anuntul activ (si il scoate de pe ecrane); urmatorul porneste imediat daca exista. */
    public Step stopActive(long now) {
        Step st = new Step();
        if (active == null) return st;
        active = null;
        if (queue.isEmpty()) st.stopScreens = true;
        else start(queue.remove(0), now, st);
        return st;
    }

    /** Opreste tot: anuntul activ si coada. */
    public Step stopAll() {
        Step st = new Step();
        boolean any = active != null || !queue.isEmpty();
        active = null;
        queue.clear();
        st.stopScreens = any;
        return st;
    }

    private void start(Item it, long now, Step st) {
        it.endsAt = now + it.secs * 1000L;
        active = it;
        st.show = it;
        st.secsLeft = it.secs;
    }

    private void sort() {
        queue.sort((a, b) -> {
            int p = Integer.compare(b.prio.ordinal(), a.prio.ordinal());
            return p != 0 ? p : Long.compare(a.seq, b.seq);
        });
    }
}
