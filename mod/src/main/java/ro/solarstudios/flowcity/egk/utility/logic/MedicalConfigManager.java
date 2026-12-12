package ro.solarstudios.flowcity.egk.utility.logic;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

public class MedicalConfigManager {
    private static final File CONFIG_FILE = new File("config/medical_config.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static volatile ConfigHolder config = new ConfigHolder();

    public static void load() {
        block12: {
            try {
                if (!CONFIG_FILE.getParentFile().exists()) {
                    CONFIG_FILE.getParentFile().mkdirs();
                }
                if (CONFIG_FILE.exists()) {
                    try (BufferedReader reader = Files.newBufferedReader(CONFIG_FILE.toPath(), StandardCharsets.UTF_8);){
                        ConfigHolder loaded = (ConfigHolder)GSON.fromJson((Reader)reader, ConfigHolder.class);
                        if (loaded != null && loaded.items != null) {
                            ConfigHolder holder = new ConfigHolder();
                            holder.items.putAll(loaded.items);
                            MedicalConfigManager.ensureDefaults(holder);
                            config = holder;
                        } else {
                            MedicalConfigManager.initDefaults();
                            MedicalConfigManager.save();
                        }
                        break block12;
                    }
                }
                MedicalConfigManager.initDefaults();
                MedicalConfigManager.save();
            }
            catch (Exception e) {
                e.printStackTrace();
                MedicalConfigManager.initDefaults();
            }
        }
    }

    public static void updateConfig(ConfigHolder newHolder) {
        if (newHolder == null) {
            return;
        }
        ConfigHolder holder = new ConfigHolder();
        if (newHolder.items != null) {
            holder.items.putAll(newHolder.items);
        }
        MedicalConfigManager.ensureDefaults(holder);
        config = holder;
    }

    public static void save() {
        try {
            File tmpFile = new File(CONFIG_FILE.getParentFile(), "medical_config.json.tmp");
            try (BufferedWriter writer = Files.newBufferedWriter(tmpFile.toPath(), StandardCharsets.UTF_8, new OpenOption[0]);){
                GSON.toJson(config, (Appendable)writer);
            }
            Files.move(tmpFile.toPath(), CONFIG_FILE.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        }
        catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void initDefaults() {
        ConfigHolder holder = new ConfigHolder();
        MedicalConfigManager.ensureDefaults(holder);
        config = holder;
    }

    private static void ensureDefaults(ConfigHolder holder) {
        holder.items.putIfAbsent("m_bandage1", new MedicalItemConfig(700, 200, 2.0f, 60, 0, false, "", 2.0f, 2400, 0, 2400, 0, 60, false));
        holder.items.putIfAbsent("m_bandage2", new MedicalItemConfig(700, 200, 4.0f, 80, 0, false, "", 4.0f, 1800, 0, 1800, 0, 90, false));
        holder.items.putIfAbsent("m_bandage3", new MedicalItemConfig(700, 200, 6.0f, 100, 0, false, "", 6.0f, 1200, 0, 1200, 0, 120, false));
        holder.items.putIfAbsent("m_bandage4", new MedicalItemConfig(700, 200, 8.0f, 120, 0, false, "", 8.0f, 600, 0, 600, 0, 150, false));
        holder.items.putIfAbsent("m_bandage5", new MedicalItemConfig(700, 200, 10.0f, 140, 0, false, "", 10.0f, 400, 0, 400, 0, 180, false));
        holder.items.putIfAbsent("m_medkit1", new MedicalItemConfig(1200, 340, 10.0f, 60, 1, true, "eutility.medkit", 4.0f, 2400, 1, 2400, 0, 60, true));
        holder.items.putIfAbsent("m_medkit2", new MedicalItemConfig(1200, 340, 12.0f, 100, 1, true, "eutility.medkit", 6.0f, 1800, 0, 1800, 0, 90, true));
        holder.items.putIfAbsent("m_medkit3", new MedicalItemConfig(1200, 340, 14.0f, 120, 1, true, "eutility.medkit", 8.0f, 1200, 0, 1200, 0, 120, true));
        holder.items.putIfAbsent("m_medkit4", new MedicalItemConfig(1200, 340, 16.0f, 140, 1, true, "eutility.medkit", 10.0f, 600, 0, 600, 0, 150, true));
    }

    public static MedicalItemConfig getConfig(Item item) {
        if (item == null) {
            return null;
        }
        try {
            ResourceLocation resourceLoc = ForgeRegistries.ITEMS.getKey(item);
            if (resourceLoc == null) {
                return null;
            }
            String name = resourceLoc.getPath();
            return MedicalConfigManager.config.items.get(name);
        }
        catch (Exception e) {
            return null;
        }
    }

    public static MedicalItemConfig getConfig(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        return MedicalConfigManager.getConfig(stack.getItem());
    }

    public static ConfigHolder getFullConfig() {
        return config;
    }

    static {
        MedicalConfigManager.load();
    }

    public static class ConfigHolder {
        public Map<String, MedicalItemConfig> items = new ConcurrentHashMap<String, MedicalItemConfig>();
    }

    public static class MedicalItemConfig {
        public int cooldownTicks;
        public int useTicks;
        public float healthToAdd;
        public int regenDurationTicks;
        public int regenAmplifier;
        public boolean requiresPermission;
        public String permissionNode;
        public float reviveHp;
        public int debuffWeaknessTicks;
        public int debuffWeaknessAmplifier;
        public int debuffSlownessTicks;
        public int debuffSlownessAmplifier;
        public int stabilizeSeconds;
        public boolean canRevive;

        public MedicalItemConfig() {
        }

        public MedicalItemConfig(int cooldownTicks, int useTicks, float healthToAdd, int regenDurationTicks, int regenAmplifier, boolean requiresPermission, String permissionNode, float reviveHp, int debuffWeaknessTicks, int debuffWeaknessAmplifier, int debuffSlownessTicks, int debuffSlownessAmplifier, int stabilizeSeconds, boolean canRevive) {
            this.cooldownTicks = cooldownTicks;
            this.useTicks = useTicks;
            this.healthToAdd = healthToAdd;
            this.regenDurationTicks = regenDurationTicks;
            this.regenAmplifier = regenAmplifier;
            this.requiresPermission = requiresPermission;
            this.permissionNode = permissionNode;
            this.reviveHp = reviveHp;
            this.debuffWeaknessTicks = debuffWeaknessTicks;
            this.debuffWeaknessAmplifier = debuffWeaknessAmplifier;
            this.debuffSlownessTicks = debuffSlownessTicks;
            this.debuffSlownessAmplifier = debuffSlownessAmplifier;
            this.stabilizeSeconds = stabilizeSeconds;
            this.canRevive = canRevive;
        }
    }
}
