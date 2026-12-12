package ro.solarstudios.flowcity.menu;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraftforge.fml.loading.FMLPaths;

/** config/flowcity-menu.json: adresa serverului, link Discord, titlu. Se creeaza singur la prima pornire. */
public final class MenuConfig {
    public String serverName = "FlowCity";
    public static final String DEFAULT_IP = "solarcityplugins.falixsrv.me";
    /** Adrese vechi: cine le are salvate in config primeste automat adresa noua. */
    private static final String[] OLD_IPS = {"91.200.220.147:25579", "node1.capitalrp.ro:25579", "node1.capitalrp.ro:25572", "node1.capitalrp.ro:25571"};
    public String serverIp = DEFAULT_IP;  // gol = foloseste adresa implicita FlowCity (oglinda serverului activ)
    /** Lista de servere editabila din meniu (SERVERE). Serverul activ e cel la care se conecteaza JOACA. */
    public java.util.List<Entry> servers = new java.util.ArrayList<>();
    public int active = 0;

    public static final class Entry {
        public String name = "";
        public String ip = "";

        public Entry() {}

        public Entry(String name, String ip) {
            this.name = name;
            this.ip = ip;
        }
    }
    public static final String DEFAULT_DISCORD = "https://dsc.gg/solarteam12";
    public String discord = DEFAULT_DISCORD; // gol = foloseste link-ul implicit
    public static final String DEFAULT_CONTENT_URL =
        "https://raw.githubusercontent.com/infodreamscapehub-bit/solarteamcore/main/content/menu-content.json";
    /** Adresa JSON-ului cu stirile/changelog-ul meniului (gol = doar continutul local/inclus). */
    public String contentUrl = DEFAULT_CONTENT_URL;
    public String tagline = "Roleplay  |  SolarStudios";
    /** "auto" = scene din config/flowcity/menu/ sau imaginea inclusa; "gradient" = doar fundal desenat din cod. */
    public String background = "auto";
    /** true = fara update instalat nu se poate intra pe server (JOACA trimite la Update Center). Implicit doar oferta. */
    public boolean forceUpdate = false;
    /** true = cand apare un build nou, se descarca singur si se instaleaza la inchiderea jocului. */
    public boolean autoUpdate = true;
    /** Hash-ul regulamentului acceptat (0 = neacceptat). Se reseteaza singur cand se schimba regulamentul. */
    public int rulesAccepted = 0;

    private static MenuConfig cached;

    public static MenuConfig get() {
        if (cached == null) cached = load();
        return cached;
    }

    /** Garanteaza o lista valida (migreaza din serverName/serverIp la prima rulare). */
    public void normalize() {
        if (servers == null) servers = new java.util.ArrayList<>();
        servers.removeIf(e -> e == null || e.ip == null || e.ip.trim().isEmpty());
        for (Entry e : servers) {
            e.ip = e.ip.trim();
            if (e.name == null || e.name.trim().isEmpty()) e.name = e.ip;
            for (String old : OLD_IPS) if (old.equals(e.ip)) e.ip = DEFAULT_IP;
        }
        if (servers.isEmpty()) {
            String ip = serverIp == null || serverIp.trim().isEmpty() ? DEFAULT_IP : serverIp.trim();
            servers.add(new Entry(serverName == null || serverName.isEmpty() ? "FlowCity" : serverName, ip));
        }
        if (active < 0 || active >= servers.size()) active = 0;
        serverIp = servers.get(active).ip;
        serverName = servers.get(active).name;
    }

    public String activeIp() {
        normalize();
        return servers.get(active).ip;
    }

    public String activeName() {
        normalize();
        return servers.get(active).name;
    }

    public void save() {
        normalize();
        try {
            Path file = FMLPaths.CONFIGDIR.get().resolve("flowcity-menu.json");
            try (Writer w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                new GsonBuilder().setPrettyPrinting().create().toJson(this, w);
            }
        } catch (IOException | RuntimeException ignored) {
            // nu e critic
        }
    }

    private static MenuConfig load() {
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        Path file = FMLPaths.CONFIGDIR.get().resolve("flowcity-menu.json");
        try {
            if (Files.exists(file)) {
                try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                    MenuConfig c = gson.fromJson(r, MenuConfig.class);
                    if (c != null) {
                        for (String old : OLD_IPS) {
                            if (old.equals(c.serverIp)) {
                                c.serverIp = DEFAULT_IP;
                                cached = c;
                                c.save();
                            }
                        }
                        c.normalize();
                        return c;
                    }
                }
            }
            MenuConfig c = new MenuConfig();
            c.normalize();
            try (Writer w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                gson.toJson(c, w);
            }
            return c;
        } catch (IOException | RuntimeException e) {
            return new MenuConfig();
        }
    }
}
