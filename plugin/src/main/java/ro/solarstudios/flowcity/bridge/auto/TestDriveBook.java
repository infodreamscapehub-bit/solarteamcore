package ro.solarstudios.flowcity.bridge.auto;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Evidenta test drive-urilor: un jucator are cel mult unul activ, exista cooldown dupa fiecare, durata e configurabila.
 * Un test drive NU creeaza proprietate: aici nu exista nicio legatura cu achizitiile si cu garajul.
 */
public final class TestDriveBook {
    public static final class Td {
        public final String id;
        public final String player;
        public final String vehicle;
        public final long startedAt;
        public final long endsAt;
        public String status = "ACTIVE";

        Td(String id, String player, String vehicle, long startedAt, long endsAt) {
            this.id = id;
            this.player = player;
            this.vehicle = vehicle;
            this.startedAt = startedAt;
            this.endsAt = endsAt;
        }
    }

    private final Map<String, Td> active = new HashMap<>();
    private final Map<String, Long> lastEnd = new HashMap<>();
    private final List<Td> history = new ArrayList<>();
    private int seq;

    /** Motivul pentru care jucatorul nu poate porni un test drive, sau null. */
    public String canStart(String player, long now, int cooldownSec, boolean licenseOk, boolean inVehicle) {
        if (active.containsKey(player)) return "Ai deja un test drive in desfasurare.";
        if (!licenseOk) return "Ai nevoie de permisul de conducere pentru un test drive.";
        if (inVehicle) return "Coboara din vehicul inainte de test drive.";
        Long le = lastEnd.get(player);
        if (le != null && now - le < cooldownSec * 1000L) return "Mai asteapta " + ((cooldownSec * 1000L - (now - le) + 999) / 1000) + " s pana la urmatorul test drive.";
        return null;
    }

    public Td start(String player, String vehicle, long now, int seconds) {
        Td t = new Td("TD" + (++seq), player, vehicle, now, now + Math.max(10, seconds) * 1000L);
        active.put(player, t);
        return t;
    }

    public Td get(String player) {
        return active.get(player);
    }

    public Td end(String player, long now, String status) {
        Td t = active.remove(player);
        if (t == null) return null;
        t.status = status;
        lastEnd.put(player, now);
        history.add(t);
        return t;
    }

    /** Testele expirate la momentul now (le scoate din activ). */
    public List<Td> expire(long now) {
        List<Td> out = new ArrayList<>();
        for (Td t : new ArrayList<>(active.values())) if (now >= t.endsAt) out.add(end(t.player, now, "EXPIRED"));
        return out;
    }

    public int activeCount() {
        return active.size();
    }

    public List<Td> history() {
        return history;
    }

    public static long remainingMs(Td t, long now) {
        return Math.max(0, t.endsAt - now);
    }
}
