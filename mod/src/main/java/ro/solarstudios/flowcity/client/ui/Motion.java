package ro.solarstudios.flowcity.client.ui;

import com.google.gson.JsonObject;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import net.minecraft.client.Minecraft;

/**
 * Preferinte globale de animatie pentru toate ecranele FlowCity noi (FTheme/FUi): viteza, miscare redusa, oprit.
 * Salvate in flowcity/motion.json. Se aplica in {@link FTheme#to} (hover, tranzitii) si {@link FTheme#ease} (intrari).
 */
public final class Motion {
    public static final int NORMAL = 0;
    public static final int REDUCED = 1;
    public static final int OFF = 2;

    public static int mode = NORMAL;
    /** 0.5 .. 2.0 */
    public static float speed = 1f;
    private static boolean loaded;

    private Motion() {}

    public static void ensure() {
        if (loaded) return;
        loaded = true;
        try {
            File f = file();
            if (!f.isFile()) return;
            try (FileReader r = new FileReader(f)) {
                JsonObject o = new com.google.gson.JsonParser().parse(r).getAsJsonObject();
                if (o.has("mode")) mode = Math.max(0, Math.min(2, o.get("mode").getAsInt()));
                if (o.has("speed")) speed = Math.max(0.5f, Math.min(2f, o.get("speed").getAsFloat()));
            }
        } catch (Exception ignored) {
            // fisier lipsa sau corupt: raman valorile implicite
        }
    }

    public static void save() {
        try (FileWriter w = new FileWriter(file())) {
            JsonObject o = new JsonObject();
            o.addProperty("mode", mode);
            o.addProperty("speed", speed);
            w.write(o.toString());
        } catch (Exception ignored) {
            // nu se poate scrie: ramane doar pe sesiune
        }
    }

    private static File file() {
        File d = new File(Minecraft.getInstance().gameDirectory, "flowcity");
        d.mkdirs();
        return new File(d, "motion.json");
    }

    /** true = fara tranzitii (miscare redusa sau oprita): intrarile apar direct. */
    public static boolean still() {
        ensure();
        return mode != NORMAL;
    }

    public static boolean off() {
        ensure();
        return mode == OFF;
    }

    public static float mul() {
        ensure();
        return speed;
    }
}
