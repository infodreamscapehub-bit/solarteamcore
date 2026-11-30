package ro.solarstudios.flowcity.bridge.eadmin;

import com.google.gson.JsonArray;

/** Serie de timp in memorie (online, TPS) cu un esantion pe minut; fara date => gol, nu valori inventate. */
public final class DashSeries {
    private final long[] ts;
    private final float[] online;
    private final float[] tps;
    private int n;
    private int head;

    public DashSeries(int capacity) {
        ts = new long[capacity];
        online = new float[capacity];
        tps = new float[capacity];
    }

    public synchronized void add(long time, int on, double tpsVal) {
        ts[head] = time;
        online[head] = on;
        tps[head] = (float) tpsVal;
        head = (head + 1) % ts.length;
        if (n < ts.length) n++;
    }

    public synchronized int size() {
        return n;
    }

    /** Esantioane in ordine cronologica: [ts, online, tps]. */
    public synchronized JsonArray toJson() {
        JsonArray a = new JsonArray();
        int start = (head - n + ts.length) % ts.length;
        for (int i = 0; i < n; i++) {
            int k = (start + i) % ts.length;
            JsonArray r = new JsonArray();
            r.add(ts[k]);
            r.add(online[k]);
            r.add(tps[k]);
            a.add(r);
        }
        return a;
    }
}
