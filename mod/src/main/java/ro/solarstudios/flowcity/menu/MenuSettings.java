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

/** Preferintele meniului, salvate local in config/flowcity/menu/settings.json (nu pleaca nicaieri). */
public final class MenuSettings {
    public boolean music = true;
    public boolean bgAnimation = true;
    public int volume = 60;
    /** Scara interfetei meniului, in procente: 85, 100, 115 sau 130. */
    public int uiScale = 100;
    public boolean performance = false;
    public boolean fps = false;

    public static final int[] SCALES = {85, 100, 115, 130};

    private static MenuSettings cached;

    public static MenuSettings get() {
        if (cached == null) cached = load();
        return cached;
    }

    /** Animatiile de fundal merg doar cu animatia pornita si fara Performance Mode. */
    public boolean animate() {
        return bgAnimation && !performance;
    }

    public float scale() {
        return uiScale / 100f;
    }

    public void normalize() {
        volume = Math.max(0, Math.min(100, volume));
        int best = SCALES[1];
        for (int s : SCALES) if (Math.abs(s - uiScale) < Math.abs(best - uiScale)) best = s;
        uiScale = best;
    }

    public void reset() {
        MenuSettings d = new MenuSettings();
        music = d.music;
        bgAnimation = d.bgAnimation;
        volume = d.volume;
        uiScale = d.uiScale;
        performance = d.performance;
        fps = d.fps;
        save();
    }

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("flowcity").resolve("menu").resolve("settings.json");
    }

    public void save() {
        normalize();
        try {
            Files.createDirectories(file().getParent());
            try (Writer w = Files.newBufferedWriter(file(), StandardCharsets.UTF_8)) {
                new GsonBuilder().setPrettyPrinting().create().toJson(this, w);
            }
        } catch (IOException | RuntimeException ignored) {
            // nu e critic
        }
    }

    private static MenuSettings load() {
        try {
            if (Files.isRegularFile(file())) {
                try (Reader r = Files.newBufferedReader(file(), StandardCharsets.UTF_8)) {
                    MenuSettings s = new Gson().fromJson(r, MenuSettings.class);
                    if (s != null) {
                        s.normalize();
                        return s;
                    }
                }
            }
        } catch (IOException | RuntimeException ignored) {
            // fisier stricat: valorile implicite
        }
        return new MenuSettings();
    }
}
