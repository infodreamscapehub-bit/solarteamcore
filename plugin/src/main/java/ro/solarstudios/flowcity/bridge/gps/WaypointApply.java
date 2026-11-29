package ro.solarstudios.flowcity.bridge.gps;

import java.util.List;
import java.util.Locale;

/**
 * Aplica waypoint-urile importate pe stocul GPS (fara salvare pe disc, ca sa se poata testa): rezolva categoria
 * fiecarei locatii, creeaza categoriile lipsa din catalog, pastreaza numele exact si nu sterge nimic.
 * Doua locatii cu acelasi nume dar in locuri diferite raman AMBELE; se sare doar peste cea care exista deja
 * (acelasi nume la cel mult {@value #SAME_DIST} blocuri).
 */
final class WaypointApply {
    private WaypointApply() {}

    static final double SAME_DIST = 24d;
    /** Categoria pentru numele pe care nicio regula nu le recunoaste. */
    static final String DEFAULT_CAT_NAME = "Puncte de interes";

    static final class Stats {
        int added;
        int skipped;
        int newCats;
        /** Locatii puse in categoria implicita (nume nerecunoscut). */
        int generic;
        /** Locatii adaugate fara inaltime (Y necunoscut in fisier). */
        int noY;
    }

    static Stats apply(GpsStore store, List<WaypointImport.Entry> list) {
        Stats st = new Stats();
        int n = 0;
        for (WaypointImport.Entry e : list) {
            n++;
            if (store.locs.size() >= GpsStore.MAX_LOCS) {
                st.skipped += list.size() - n + 1;
                break;
            }
            if (hasLoc(store, e.name, e.x, e.z)) {
                st.skipped++;
                continue;
            }
            GpsStore.Cat cat = resolve(store, e.cat, st);
            if (cat == null) {
                st.skipped++;
                continue;
            }
            if (e.cat.isEmpty() || !e.cat.equalsIgnoreCase(cat.id)) st.generic++;
            GpsStore.Loc l = new GpsStore.Loc();
            l.name = e.name;
            l.cat = cat.id;
            l.x = e.x;
            l.z = e.z;
            if (e.hasY) {
                l.y = (int) Math.round(e.y);
                l.hasY = true;
            } else {
                st.noY++;
            }
            // culoarea din fisier bate culoarea categoriei; fara ea (sau in afara paletei), locatia o mosteneste
            if (e.color != 0) l.color = String.format(Locale.ROOT, "#%06X", e.color & 0xFFFFFF);
            l.enabled = !e.disabled;
            l.id = store.uniqueId(WaypointImport.normalize(l.name), false);
            store.locs.add(l);
            st.added++;
        }
        return st;
    }

    /** Categoria cu id-ul dat; daca lipseste dar e in catalog se creeaza; altfel categoria implicita „Puncte de interes". */
    private static GpsStore.Cat resolve(GpsStore store, String id, Stats st) {
        if (id != null && !id.isEmpty()) {
            GpsStore.Cat c = store.cat(id);
            if (c != null) return c;
            for (String[] k : GpsCatalog.CATS) {
                if (!k[0].equalsIgnoreCase(id)) continue;
                if (store.cats.size() >= GpsStore.MAX_CATS) return null;
                c = new GpsStore.Cat();
                c.id = k[0];
                c.name = k[1];
                c.group = k[2];
                c.icon = k[3];
                c.color = k[4];
                c.enabled = true;
                store.cats.add(c);
                st.newCats++;
                return c;
            }
        }
        for (GpsStore.Cat c : store.cats) if (c.name.equalsIgnoreCase(DEFAULT_CAT_NAME)) return c;
        if (store.cats.size() >= GpsStore.MAX_CATS) return null;
        GpsStore.Cat c = new GpsStore.Cat();
        String base = "PUNCTE_DE_INTERES";
        String cid = base;
        int i = 2;
        while (store.cat(cid) != null) cid = base + "_" + (i++);
        c.id = cid;
        c.name = DEFAULT_CAT_NAME;
        c.group = "";
        c.icon = "pin";
        c.color = "#4DA3FF";
        c.enabled = true;
        store.cats.add(c);
        st.newCats++;
        return c;
    }

    /** Exista deja o locatie cu acelasi nume, aproape de aceste coordonate? */
    static boolean hasLoc(GpsStore store, String name, double x, double z) {
        for (GpsStore.Loc l : store.locs) {
            // comparam formele normalizate: "ʙᴀɴᴄᴀ" si "Banca" sunt aceeasi locatie
            if (!WaypointImport.normalize(l.name).equalsIgnoreCase(WaypointImport.normalize(name))) continue;
            double dx = l.x - x;
            double dz = l.z - z;
            if (dx * dx + dz * dz <= SAME_DIST * SAME_DIST) return true;
        }
        return false;
    }
}
