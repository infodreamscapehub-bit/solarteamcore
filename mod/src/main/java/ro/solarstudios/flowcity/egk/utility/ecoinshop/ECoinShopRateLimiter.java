package ro.solarstudios.flowcity.egk.utility.ecoinshop;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ECoinShopRateLimiter {
    private static final Map<Key, Long> LAST = new ConcurrentHashMap<Key, Long>();

    private ECoinShopRateLimiter() {
    }

    public static boolean allow(UUID player, Action action) {
        long delay = switch (action) {
            default -> throw new IncompatibleClassChangeError();
            case REFRESH -> 750L;
            case PURCHASE -> 1000L;
            case CLAIM -> 750L;
            case ADMIN -> 500L;
        };
        long now = System.nanoTime();
        Key key = new Key(player, action);
        Long previous = LAST.get(key);
        if (previous == null || now - previous >= delay * 1000000L) {
            LAST.put(key, now);
            return true;
        }
        return false;
    }

    public static void clear(UUID player) {
        LAST.keySet().removeIf(k -> k.player.equals(player));
    }

    public static void clearAll() {
        LAST.clear();
    }

    public static enum Action {
        REFRESH,
        PURCHASE,
        CLAIM,
        ADMIN;

    }

    private record Key(UUID player, Action action) {
    }
}
