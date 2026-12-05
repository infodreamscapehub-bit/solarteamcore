package ro.solarstudios.flowcity.menu;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerStatusPinger;

/** Status live al serverului (online, jucatori, ping) pentru meniul principal. Reimprospatat la ~15s. */
public final class StatusPing {
    private StatusPing() {}

    private static final ExecutorService POOL = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "FlowCity-StatusPing");
        t.setDaemon(true);
        return t;
    });
    private static final ServerStatusPinger PINGER = new ServerStatusPinger();
    private static ServerData data;
    private static String address = "";
    private static long lastStart;
    private static volatile boolean running;
    private static volatile boolean failed;
    private static long answeredAt;

    public static boolean online;
    public static boolean known;
    public static int players = -1;
    public static int max = -1;
    public static long ping = -1;
    /** Raportate de server la ultimul raspuns (goale / 0 pana raspunde). */
    public static volatile String motd = "";
    public static volatile String version = "";
    public static volatile int protocol;
    /** Cand a raspuns ultima oara serverul (ms epoca, 0 = niciodata). */
    public static volatile long lastAnswer;

    /** Cere o verificare noua cat mai curand (butonul RETRY). */
    public static void recheck() {
        if (!running) lastStart = 0;
    }

    /** Apelat la fiecare tick de meniu. */
    public static void tick(String ip) {
        try {
            PINGER.tick();
        } catch (RuntimeException ignored) {
            // conexiune inchisa
        }
        long now = System.currentTimeMillis();
        if (!address.isEmpty() && !address.equals(ip)) { // serverul activ s-a schimbat: reia statusul de la zero
            known = false;
            online = false;
            players = -1;
            max = -1;
            ping = -1L;
            motd = "";
            version = "";
            running = false;
            lastStart = 0;
            data = null;
            address = "";
        }
        if (data != null) read(now);
        if (!running && now - lastStart > 15000) start(ip, now);
        if (running && now - lastStart > 8000) {
            running = false;
            if (answeredAt < lastStart) {
                online = false;
                known = true;
            }
        }
    }

    private static void start(String ip, long now) {
        lastStart = now;
        running = true;
        failed = false;
        address = ip;
        final ServerData sd = new ServerData("FlowCity", ip, false);
        sd.ping = -1L;
        data = sd;
        POOL.execute(() -> {
            try {
                PINGER.pingServer(sd, () -> { });
            } catch (Exception e) {
                failed = true;
            }
        });
    }

    private static void read(long now) {
        ServerData sd = data;
        if (failed) {
            online = false;
            known = true;
            running = false;
            return;
        }
        if (sd.status != null) {
            int[] pm = StatusParse.players(sd.status.getString());
            if (pm != null) {
                players = pm[0];
                max = pm[1];
                online = true;
                known = true;
            }
        }
        if (sd.status != null) {
            if (sd.motd != null) motd = sd.motd.getString();
            if (sd.version != null) version = sd.version.getString();
            protocol = sd.protocol;
        }
        if (sd.ping >= 0) {
            lastAnswer = now;
            ping = sd.ping;
            online = true;
            known = true;
            answeredAt = now;
            running = false;
        }
    }
}
