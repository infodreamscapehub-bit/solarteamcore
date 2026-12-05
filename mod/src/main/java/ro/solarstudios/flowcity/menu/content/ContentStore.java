package ro.solarstudios.flowcity.menu.content;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraftforge.fml.loading.FMLPaths;
import ro.solarstudios.flowcity.menu.MenuConfig;

/**
 * Sursa continutului meniului. Ordinea: (1) config/flowcity/menu/content.json, daca exista (modul local al
 * administratorului); (2) adresa "contentUrl" din config/flowcity-menu.json, descarcata in fundal si pastrata in cache;
 * (3) ultimul cache; (4) continutul inclus in mod. Nu blocheaza niciodata desenarea: descarcarea ruleaza pe un fir separat.
 */
public final class ContentStore {
    private ContentStore() {}

    public enum State { IDLE, LOADING, OK, ERROR }

    private static final String BUNDLED = "/assets/flowcitycore/menu/content.json";
    private static final int MAX_BYTES = 1024 * 1024;
    private static final long MIN_INTERVAL = 5 * 60_000L;

    private static volatile MenuContent content;
    private static volatile State state = State.IDLE;
    private static volatile String error = "";
    private static volatile String source = "";
    private static volatile long fetchedAt;
    private static volatile boolean running;
    private static long lastStart;

    public static Path dir() {
        return FMLPaths.CONFIGDIR.get().resolve("flowcity").resolve("menu");
    }

    public static Path localFile() {
        return dir().resolve("content.json");
    }

    private static Path cacheFile() {
        return dir().resolve("content.cache.json");
    }

    public static State state() {
        return state;
    }

    public static String error() {
        return error;
    }

    /** De unde vine continutul afisat acum: LOCAL, ONLINE, CACHE sau INCLUS. */
    public static String source() {
        return source;
    }

    public static long fetchedAt() {
        return fetchedAt;
    }

    public static boolean isRemote() {
        String u = MenuConfig.get().contentUrl;
        return u != null && MenuContent.safeUrl(u);
    }

    public static MenuContent get() {
        MenuContent c = content;
        if (c == null) {
            c = loadOffline();
            content = c;
        }
        return c;
    }

    private static String read(Path p) throws IOException {
        return new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
    }

    private static MenuContent loadOffline() {
        try {
            if (Files.isRegularFile(localFile())) {
                MenuContent c = MenuContent.parse(read(localFile()));
                if (c != null) {
                    source = "LOCAL";
                    state = State.OK;
                    return c;
                }
                error = "content.json local invalid";
            }
        } catch (IOException | RuntimeException ignored) {
            // trece la urmatoarea sursa
        }
        try {
            if (Files.isRegularFile(cacheFile())) {
                MenuContent c = MenuContent.parse(read(cacheFile()));
                if (c != null) {
                    source = "CACHE";
                    return c;
                }
            }
        } catch (IOException | RuntimeException ignored) {
            // cache stricat
        }
        try (InputStream in = ContentStore.class.getResourceAsStream(BUNDLED)) {
            if (in != null) {
                MenuContent c = MenuContent.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
                if (c != null) {
                    source = "INCLUS";
                    return c;
                }
            }
        } catch (IOException | RuntimeException ignored) {
            // fara continut inclus
        }
        source = "GOL";
        MenuContent empty = new MenuContent();
        empty.normalize();
        return empty;
    }

    /** Reincarca din sursa configurata. force = ignora intervalul minim intre doua descarcari. */
    public static void refresh(boolean force) {
        long now = System.currentTimeMillis();
        if (Files.isRegularFile(localFile())) {
            MenuContent c = MenuContent.parse(safeRead(localFile()));
            if (c != null) {
                content = c;
                source = "LOCAL";
                state = State.OK;
                error = "";
                fetchedAt = now;
                return;
            }
        }
        if (!isRemote()) {
            if (content == null) content = loadOffline();
            state = content == null ? State.IDLE : State.OK;
            return;
        }
        if (running || (!force && now - lastStart < MIN_INTERVAL && state == State.OK)) return;
        lastStart = now;
        running = true;
        state = State.LOADING;
        final String url = MenuConfig.get().contentUrl.trim();
        Thread t = new Thread(() -> fetch(url), "flowcity-menu-content");
        t.setDaemon(true);
        t.start();
    }

    private static String safeRead(Path p) {
        try {
            return read(p);
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    private static void fetch(String url) {
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(6000);
            c.setReadTimeout(8000);
            c.setRequestProperty("User-Agent", "FlowCity-Menu");
            c.setRequestProperty("Accept", "application/json");
            int code = c.getResponseCode();
            if (code != 200) throw new IOException("HTTP " + code);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            try (InputStream in = c.getInputStream()) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) {
                    bo.write(buf, 0, n);
                    if (bo.size() > MAX_BYTES) throw new IOException("raspuns prea mare");
                }
            }
            String json = new String(bo.toByteArray(), StandardCharsets.UTF_8);
            MenuContent parsed = MenuContent.parse(json);
            if (parsed == null) throw new IOException("JSON invalid");
            try {
                Files.createDirectories(dir());
                Files.write(cacheFile(), json.getBytes(StandardCharsets.UTF_8));
            } catch (IOException ignored) {
                // cache-ul nu e critic
            }
            content = parsed;
            source = "ONLINE";
            error = "";
            fetchedAt = System.currentTimeMillis();
            state = State.OK;
        } catch (IOException | RuntimeException e) {
            error = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            if (content == null) content = loadOffline();
            state = State.ERROR;
        } finally {
            running = false;
        }
    }
}
