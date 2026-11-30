package ro.solarstudios.flowcity.menu;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.forgespi.language.IModInfo;
import ro.solarstudios.flowcity.FlowCity;
import ro.solarstudios.flowcity.update.UpdateChecker;

/** Informatii reale despre joc si modpack, citite din Forge (ModList) si din metadatele modului; nimic hardcodat. */
public final class GameInfo {
    private GameInfo() {}

    public static final class Comp {
        public final String id;
        public final String name;
        public final String version;

        Comp(String id, String name, String version) {
            this.id = id;
            this.name = name;
            this.version = version;
        }
    }

    public static String mcVersion() {
        try {
            return net.minecraft.util.SharedConstants.getCurrentVersion().getName();
        } catch (RuntimeException | LinkageError e) {
            return "?";
        }
    }

    public static int protocol() {
        try {
            return net.minecraft.util.SharedConstants.getCurrentVersion().getProtocolVersion();
        } catch (RuntimeException | LinkageError e) {
            return 0;
        }
    }

    public static String loader() {
        try {
            String v = net.minecraftforge.versions.forge.ForgeVersion.getVersion();
            return v == null || v.isEmpty() ? "Forge" : "Forge " + v;
        } catch (RuntimeException | LinkageError e) {
            return "Forge";
        }
    }

    /** Versiunea modului FlowCity din metadate (jar); "dev" cand ruleaza din IDE (fara jar). */
    public static String modVersion() {
        String v = "";
        try {
            v = ModList.get().getModContainerById(FlowCity.MODID).map(c -> String.valueOf(c.getModInfo().getVersion())).orElse("");
        } catch (RuntimeException | LinkageError ignored) {
            // ramane gol
        }
        if (v.isEmpty() || v.contains("$") || "NONE".equalsIgnoreCase(v)) return "dev";
        return v;
    }

    /** "1.0.0 (build 42)" - build-ul vine din build.properties din jar (CI); lipseste in dev. */
    public static String packVersion() {
        int b = UpdateChecker.currentBuild();
        return b > 0 ? modVersion() + " (build " + b + ")" : modVersion();
    }

    public static int componentCount() {
        return ModList.get().size();
    }

    /** Toate modurile incarcate, sortate dupa nume. */
    public static List<Comp> components() {
        List<Comp> out = new ArrayList<>();
        for (IModInfo m : ModList.get().getMods()) {
            out.add(new Comp(m.getModId(), m.getDisplayName(), String.valueOf(m.getVersion())));
        }
        out.sort(Comparator.comparing((Comp c) -> c.name.toLowerCase(Locale.ROOT)));
        return out;
    }

    /** Dependentele obligatorii declarate de moduri care nu sunt incarcate (in mod normal Forge nici nu porneste cu ele lipsa). */
    public static List<String> missingDependencies() {
        List<String> missing = new ArrayList<>();
        ModList ml = ModList.get();
        for (IModInfo m : ml.getMods()) {
            for (IModInfo.ModVersion d : m.getDependencies()) {
                String id = d.getModId();
                if (!d.isMandatory() || "minecraft".equals(id) || "forge".equals(id)) continue;
                if (!ml.isLoaded(id) && !missing.contains(id)) missing.add(id);
            }
        }
        return missing;
    }
}
