package ro.solarstudios.flowcity.bridge.gates;

import java.util.HashMap;
import java.util.Map;

/** Limitare de rata: cel mult {@code max} actiuni pe cheie in fereastra {@code windowMs}. Toate verificarile se fac pe server. */
public final class RateLimiter {
    private final int max;
    private final long windowMs;
    private final Map<String, long[]> hits = new HashMap<String, long[]>();

    public RateLimiter(int max, long windowMs) {
        this.max = Math.max(1, max);
        this.windowMs = windowMs;
    }

    public synchronized boolean tryAcquire(String key, long now) {
        long[] h = hits.get(key);
        if (h == null) {
            h = new long[max];
            java.util.Arrays.fill(h, Long.MIN_VALUE);
            hits.put(key, h);
        }
        int free = -1;
        for (int i = 0; i < h.length; i++) {
            if (h[i] == Long.MIN_VALUE || now - h[i] >= windowMs) {
                free = i;
                break;
            }
        }
        if (free < 0) return false;
        h[free] = now;
        return true;
    }

    public synchronized void clear() {
        hits.clear();
    }

    /** Curata cheile expirate (apelat din cand in cand). */
    public synchronized void purge(long now) {
        hits.values().removeIf(h -> {
            for (long t : h) if (t != Long.MIN_VALUE && now - t < windowMs) return false;
            return true;
        });
    }
}
