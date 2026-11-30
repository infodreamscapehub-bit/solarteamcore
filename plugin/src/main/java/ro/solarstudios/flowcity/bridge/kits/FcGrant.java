package ro.solarstudios.flowcity.bridge.kits;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Acordarea itemelor FlowCity cu serial (statie, catuse, bodycam...) dintr-un kit. Itemul se emite EXACT prin framework-ul de iteme
 * (serial unic inregistrat in {@code Serials}), apoi se pune in inventar. Totul e atomic: daca un rand nu se poate emite sau nu mai e loc,
 * tot ce s-a emis pana atunci se scoate din inventar iar serialele se sterg (nu raman serial consumat si nici item orfan). Fara Bukkit: testabil.
 */
public final class FcGrant {
    private FcGrant() {}

    /** Un item emis: id-ul de echipament, serialul si un handle opac al stivei reale. */
    public static final class Minted {
        public final String itemId;
        public final String serial;
        public final Object stack;
        public final String name;

        public Minted(String itemId, String serial, Object stack, String name) {
            this.itemId = itemId;
            this.serial = serial;
            this.stack = stack;
            this.name = name;
        }
    }

    /** Puntea spre lumea reala (plugin: ItemsModule + inventarul Bukkit; in teste: simulare). */
    public interface Port {
        /** Emite un item nou cu serial; null daca id-ul nu poate fi emis. */
        Minted mint(UUID owner, String itemId);

        /** Pune itemul in inventar; false daca nu e loc (nimic nu se schimba). */
        boolean place(UUID owner, Minted m);

        /** Scoate itemul pus (dupa serial) din inventar. */
        void remove(UUID owner, Minted m);

        /** Sterge serialul emis (niciodata livrat). */
        void forget(String serial);

        /** Jucatorul poarta deja un item valid (serial neinvalidat) de acest fel. */
        boolean has(UUID owner, String itemId);
    }

    public static final class Outcome {
        public boolean ok;
        /** OK | FULL | MISSING | ERR */
        public String code = "ERR";
        public String msg = "";
        public final List<Minted> placed = new ArrayList<>();
        /** Randurile sarite fiindca jucatorul are deja un item valid de acest fel (nu se dubleaza echipamentul la fiecare revendicare). */
        public final List<String> skipped = new ArrayList<>();
    }

    public static Outcome grant(Port port, UUID owner, List<KitItem> rows) {
        Outcome o = new Outcome();
        Minted pending = null;
        try {
            for (KitItem k : rows) {
                int n = Math.max(1, Math.min(16, k.count));
                if (n == 1 && port.has(owner, k.id)) {
                    o.skipped.add(k.id);
                    continue;
                }
                for (int i = 0; i < n; i++) {
                    pending = port.mint(owner, k.id);
                    if (pending == null) {
                        rollback(port, owner, o);
                        o.code = "MISSING";
                        o.msg = "Itemul FlowCity \"" + k.id + "\" nu există (modulul de iteme nu e activ).";
                        return o;
                    }
                    if (!port.place(owner, pending)) {
                        port.forget(pending.serial);
                        pending = null;
                        rollback(port, owner, o);
                        o.code = "FULL";
                        o.msg = "Inventar plin.";
                        return o;
                    }
                    o.placed.add(pending);
                    pending = null;
                }
            }
        } catch (RuntimeException e) {
            if (pending != null) {
                try {
                    port.forget(pending.serial);
                } catch (RuntimeException ignored) {
                    // cel mai bun efort
                }
            }
            rollback(port, owner, o);
            o.code = "ERR";
            o.msg = "Emiterea itemelor a eșuat: " + e.getMessage();
            return o;
        }
        o.ok = true;
        o.code = "OK";
        return o;
    }

    /** Anuleaza tot ce a emis {@link #grant}: scoate din inventar si sterge serialele. Idempotent (a doua apelare nu face nimic). */
    public static void rollback(Port port, UUID owner, Outcome o) {
        for (Minted m : new ArrayList<>(o.placed)) {
            try {
                port.remove(owner, m);
            } catch (RuntimeException ignored) {
                // continuam: serialul trebuie sters oricum
            }
            try {
                port.forget(m.serial);
            } catch (RuntimeException ignored) {
                // idem
            }
        }
        o.placed.clear();
        o.ok = false;
    }
}
