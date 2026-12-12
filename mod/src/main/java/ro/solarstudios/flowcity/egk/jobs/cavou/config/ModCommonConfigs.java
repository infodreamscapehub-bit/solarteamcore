package ro.solarstudios.flowcity.egk.jobs.cavou.config;

import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeConfigSpec;

public class ModCommonConfigs {
    public static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.ConfigValue<Double> BRONZE_COIN_CHANCE;
    public static final ForgeConfigSpec.ConfigValue<Double> SILVER_COIN_CHANCE;
    public static final ForgeConfigSpec.ConfigValue<Double> GOLD_COIN_CHANCE;
    public static final ForgeConfigSpec.ConfigValue<Double> GOLDEN_DAGGER_CHANCE;
    public static final ForgeConfigSpec.ConfigValue<Double> GHOST_SPAWN_X;
    public static final ForgeConfigSpec.ConfigValue<Double> GHOST_SPAWN_Y;
    public static final ForgeConfigSpec.ConfigValue<Double> GHOST_SPAWN_Z;
    public static final ForgeConfigSpec.ConfigValue<Double> GHOST_SPAWN_RADIUS;
    public static final ForgeConfigSpec.ConfigValue<Double> GHOST_SPAWN_CHANCE;
    public static final ForgeConfigSpec.ConfigValue<Integer> COOLDOWN_MINUTES;
    public static final ForgeConfigSpec.ConfigValue<Integer> BRONZE_COIN_MIN;
    public static final ForgeConfigSpec.ConfigValue<Integer> BRONZE_COIN_MAX;
    public static final ForgeConfigSpec.ConfigValue<Integer> SILVER_COIN_MIN;
    public static final ForgeConfigSpec.ConfigValue<Integer> SILVER_COIN_MAX;
    public static final ForgeConfigSpec.ConfigValue<Integer> GOLD_COIN_MIN;
    public static final ForgeConfigSpec.ConfigValue<Integer> GOLD_COIN_MAX;
    public static final ForgeConfigSpec.ConfigValue<Double> GOLD_CHAIN_CHANCE;
    public static final ForgeConfigSpec.ConfigValue<Double> GOLD_RING_CHANCE;
    public static final ForgeConfigSpec.ConfigValue<Double> ROYAL_CROWN_CHANCE;
    public static final ForgeConfigSpec.ConfigValue<Double> SILVER_CHAIN_CHANCE;
    public static final ForgeConfigSpec.ConfigValue<Double> SILVER_RING_CHANCE;
    public static final ForgeConfigSpec.ConfigValue<Integer> GOLD_CHAIN_MIN;
    public static final ForgeConfigSpec.ConfigValue<Integer> GOLD_CHAIN_MAX;
    public static final ForgeConfigSpec.ConfigValue<Integer> GOLD_RING_MIN;
    public static final ForgeConfigSpec.ConfigValue<Integer> GOLD_RING_MAX;
    public static final ForgeConfigSpec.ConfigValue<Integer> ROYAL_CROWN_MIN;
    public static final ForgeConfigSpec.ConfigValue<Integer> ROYAL_CROWN_MAX;
    public static final ForgeConfigSpec.ConfigValue<Integer> SILVER_CHAIN_MIN;
    public static final ForgeConfigSpec.ConfigValue<Integer> SILVER_CHAIN_MAX;
    public static final ForgeConfigSpec.ConfigValue<Integer> SILVER_RING_MIN;
    public static final ForgeConfigSpec.ConfigValue<Integer> SILVER_RING_MAX;
    public static final ForgeConfigSpec.ConfigValue<Double> ALUMINUM_TEETH_CHANCE;
    public static final ForgeConfigSpec.ConfigValue<Integer> ALUMINUM_TEETH_MIN;
    public static final ForgeConfigSpec.ConfigValue<Integer> ALUMINUM_TEETH_MAX;
    public static final ForgeConfigSpec.ConfigValue<Double> ALUMINUM_DOG_TAG_CHANCE;
    public static final ForgeConfigSpec.ConfigValue<Integer> ALUMINUM_DOG_TAG_MIN;
    public static final ForgeConfigSpec.ConfigValue<Integer> ALUMINUM_DOG_TAG_MAX;
    public static final ForgeConfigSpec.ConfigValue<Integer> MERCHANT_DESPAWN_SECONDS;
    public static final ForgeConfigSpec.ConfigValue<Integer> MERCHANT_WALK_RADIUS;
    public static final ForgeConfigSpec.ConfigValue<Integer> ROB_START_HOUR;
    public static final ForgeConfigSpec.ConfigValue<Integer> ROB_END_HOUR;

    public static boolean isRobberyTime(Level level) {
        int end;
        if (level == null) {
            return true;
        }
        int start = (Integer)ROB_START_HOUR.get();
        if (start == (end = ((Integer)ROB_END_HOUR.get()).intValue())) {
            return true;
        }
        long dayTime = level.getDayTime() % 24000L;
        int currentHour = (int)((dayTime / 1000L + 6L) % 24L);
        if (start < end) {
            return currentHour >= start && currentHour < end;
        }
        return currentHour >= start || currentHour < end;
    }

    public static String getRobberyHoursFormatted() {
        int end;
        int start = (Integer)ROB_START_HOUR.get();
        if (start == (end = ((Integer)ROB_END_HOUR.get()).intValue())) {
            return "permanent (24/7)";
        }
        return String.format("%02d:00 si %02d:00", start, end);
    }

    public static LootConfigSnapshot getLootSnapshot() {
        return new LootConfigSnapshot((Double)BRONZE_COIN_CHANCE.get(), (Integer)BRONZE_COIN_MIN.get(), (Integer)BRONZE_COIN_MAX.get(), (Double)SILVER_COIN_CHANCE.get(), (Integer)SILVER_COIN_MIN.get(), (Integer)SILVER_COIN_MAX.get(), (Double)GOLD_COIN_CHANCE.get(), (Integer)GOLD_COIN_MIN.get(), (Integer)GOLD_COIN_MAX.get(), (Double)GOLDEN_DAGGER_CHANCE.get(), (Double)GOLD_CHAIN_CHANCE.get(), (Integer)GOLD_CHAIN_MIN.get(), (Integer)GOLD_CHAIN_MAX.get(), (Double)GOLD_RING_CHANCE.get(), (Integer)GOLD_RING_MIN.get(), (Integer)GOLD_RING_MAX.get(), (Double)ROYAL_CROWN_CHANCE.get(), (Integer)ROYAL_CROWN_MIN.get(), (Integer)ROYAL_CROWN_MAX.get(), (Double)SILVER_CHAIN_CHANCE.get(), (Integer)SILVER_CHAIN_MIN.get(), (Integer)SILVER_CHAIN_MAX.get(), (Double)SILVER_RING_CHANCE.get(), (Integer)SILVER_RING_MIN.get(), (Integer)SILVER_RING_MAX.get(), (Double)ALUMINUM_TEETH_CHANCE.get(), (Integer)ALUMINUM_TEETH_MIN.get(), (Integer)ALUMINUM_TEETH_MAX.get(), (Double)ALUMINUM_DOG_TAG_CHANCE.get(), (Integer)ALUMINUM_DOG_TAG_MIN.get(), (Integer)ALUMINUM_DOG_TAG_MAX.get());
    }

    static {
        BUILDER.push("grave_loot_settings");
        GHOST_SPAWN_X = BUILDER.comment("X coordinate for ghost spawn area").define("ghostSpawnX", (Object)100.0);
        GHOST_SPAWN_Y = BUILDER.comment("Y coordinate for ghost spawn area").define("ghostSpawnY", (Object)64.0);
        GHOST_SPAWN_Z = BUILDER.comment("Z coordinate for ghost spawn area").define("ghostSpawnZ", (Object)100.0);
        GHOST_SPAWN_RADIUS = BUILDER.comment("Radius around coordinates for ghost spawn area").define("ghostSpawnRadius", (Object)30.0);
        GHOST_SPAWN_CHANCE = BUILDER.comment("Chance for ghost to spawn every 10 seconds").defineInRange("ghostSpawnChance", 0.1, 0.0, 1.0);
        COOLDOWN_MINUTES = BUILDER.comment("Cooldown in minutes before the crypt resets and relocks").defineInRange("cooldownMinutes", 20, 1, 1440);
        BRONZE_COIN_CHANCE = BUILDER.comment("Chance to spawn Ancient Bronze Coins (0.0 = 0%, 1.0 = 100%)").defineInRange("bronzeCoinChance", 0.7, 0.0, 1.0);
        BRONZE_COIN_MIN = BUILDER.comment("Minimum amount of Ancient Bronze Coins when spawned").defineInRange("bronzeCoinMin", 2, 1, 64);
        BRONZE_COIN_MAX = BUILDER.comment("Maximum amount of Ancient Bronze Coins when spawned").defineInRange("bronzeCoinMax", 8, 1, 64);
        SILVER_COIN_CHANCE = BUILDER.comment("Chance to spawn Ancient Silver Coins (0.0 = 0%, 1.0 = 100%)").defineInRange("silverCoinChance", 0.6, 0.0, 1.0);
        SILVER_COIN_MIN = BUILDER.comment("Minimum amount of Ancient Silver Coins when spawned").defineInRange("silverCoinMin", 1, 1, 64);
        SILVER_COIN_MAX = BUILDER.comment("Maximum amount of Ancient Silver Coins when spawned").defineInRange("silverCoinMax", 4, 1, 64);
        GOLD_COIN_CHANCE = BUILDER.comment("Chance to spawn Ancient Gold Coins (0.0 = 0%, 1.0 = 100%)").defineInRange("goldCoinChance", 0.35, 0.0, 1.0);
        GOLD_COIN_MIN = BUILDER.comment("Minimum amount of Ancient Gold Coins when spawned").defineInRange("goldCoinMin", 1, 1, 64);
        GOLD_COIN_MAX = BUILDER.comment("Maximum amount of Ancient Gold Coins when spawned").defineInRange("goldCoinMax", 3, 1, 64);
        GOLDEN_DAGGER_CHANCE = BUILDER.comment("Chance to spawn the Golden Dagger (0.0 = 0%, 1.0 = 100%)").defineInRange("goldenDaggerChance", 0.15, 0.0, 1.0);
        GOLD_CHAIN_CHANCE = BUILDER.comment("Chance to spawn Gold Chain (0.0 = 0%, 1.0 = 100%)").defineInRange("goldChainChance", 0.3, 0.0, 1.0);
        GOLD_CHAIN_MIN = BUILDER.comment("Minimum amount of Gold Chains").defineInRange("goldChainMin", 1, 1, 64);
        GOLD_CHAIN_MAX = BUILDER.comment("Maximum amount of Gold Chains").defineInRange("goldChainMax", 3, 1, 64);
        GOLD_RING_CHANCE = BUILDER.comment("Chance to spawn Gold Ring (0.0 = 0%, 1.0 = 100%)").defineInRange("goldRingChance", 0.25, 0.0, 1.0);
        GOLD_RING_MIN = BUILDER.comment("Minimum amount of Gold Rings").defineInRange("goldRingMin", 1, 1, 64);
        GOLD_RING_MAX = BUILDER.comment("Maximum amount of Gold Rings").defineInRange("goldRingMax", 4, 1, 64);
        ROYAL_CROWN_CHANCE = BUILDER.comment("Chance to spawn Royal Crown (0.0 = 0%, 1.0 = 100%)").defineInRange("royalCrownChance", 0.05, 0.0, 1.0);
        ROYAL_CROWN_MIN = BUILDER.comment("Minimum amount of Royal Crowns").defineInRange("royalCrownMin", 1, 1, 64);
        ROYAL_CROWN_MAX = BUILDER.comment("Maximum amount of Royal Crowns").defineInRange("royalCrownMax", 1, 1, 64);
        SILVER_CHAIN_CHANCE = BUILDER.comment("Chance to spawn Silver Chain (0.0 = 0%, 1.0 = 100%)").defineInRange("silverChainChance", 0.4, 0.0, 1.0);
        SILVER_CHAIN_MIN = BUILDER.comment("Minimum amount of Silver Chains").defineInRange("silverChainMin", 1, 1, 64);
        SILVER_CHAIN_MAX = BUILDER.comment("Maximum amount of Silver Chains").defineInRange("silverChainMax", 4, 1, 64);
        SILVER_RING_CHANCE = BUILDER.comment("Chance to spawn Silver Ring (0.0 = 0%, 1.0 = 100%)").defineInRange("silverRingChance", 0.35, 0.0, 1.0);
        SILVER_RING_MIN = BUILDER.comment("Minimum amount of Silver Rings").defineInRange("silverRingMin", 1, 1, 64);
        SILVER_RING_MAX = BUILDER.comment("Maximum amount of Silver Rings").defineInRange("silverRingMax", 5, 1, 64);
        ALUMINUM_TEETH_CHANCE = BUILDER.comment("Chance to spawn Aluminum Teeth (0.0 = 0%, 1.0 = 100%)").defineInRange("aluminumTeethChance", 0.5, 0.0, 1.0);
        ALUMINUM_TEETH_MIN = BUILDER.comment("Minimum amount of Aluminum Teeth").defineInRange("aluminumTeethMin", 1, 1, 64);
        ALUMINUM_TEETH_MAX = BUILDER.comment("Maximum amount of Aluminum Teeth").defineInRange("aluminumTeethMax", 4, 1, 64);
        ALUMINUM_DOG_TAG_CHANCE = BUILDER.comment("Chance to spawn Aluminum Dog Tags (0.0 = 0%, 1.0 = 100%)").defineInRange("aluminumDogTagChance", 0.4, 0.0, 1.0);
        ALUMINUM_DOG_TAG_MIN = BUILDER.comment("Minimum amount of Aluminum Dog Tags").defineInRange("aluminumDogTagMin", 1, 1, 64);
        ALUMINUM_DOG_TAG_MAX = BUILDER.comment("Maximum amount of Aluminum Dog Tags").defineInRange("aluminumDogTagMax", 3, 1, 64);
        MERCHANT_DESPAWN_SECONDS = BUILDER.comment("Timpul in secunde pana cand negustorul de cavouri se despawneaza (0 = infinit)").defineInRange("merchantDespawnSeconds", 0, 0, 86400);
        MERCHANT_WALK_RADIUS = BUILDER.comment("Raza maxima de deplasare a negustorului fata de punctul de spawn").defineInRange("merchantWalkRadius", 15, 2, 100);
        ROB_START_HOUR = BUILDER.comment("Ora de inceput pentru jafuri cavouri in-game (0 - 23)").defineInRange("robStartHour", 18, 0, 23);
        ROB_END_HOUR = BUILDER.comment("Ora de sfarsit pentru jafuri cavouri in-game (0 - 23)").defineInRange("robEndHour", 6, 0, 23);
        BUILDER.pop();
        SPEC = BUILDER.build();
    }

    public record LootConfigSnapshot(double bronzeChance, int bronzeMin, int bronzeMax, double silverChance, int silverMin, int silverMax, double goldChance, int goldMin, int goldMax, double daggerChance, double goldChainChance, int goldChainMin, int goldChainMax, double goldRingChance, int goldRingMin, int goldRingMax, double royalCrownChance, int royalCrownMin, int royalCrownMax, double silverChainChance, int silverChainMin, int silverChainMax, double silverRingChance, int silverRingMin, int silverRingMax, double aluminumTeethChance, int aluminumTeethMin, int aluminumTeethMax, double aluminumDogTagChance, int aluminumDogTagMin, int aluminumDogTagMax) {
    }
}
