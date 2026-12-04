package ro.solarstudios.flowcity.gear;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Protectia vestelor (config/flowcity-vests.toml). Categorii: LIGHT / STANDARD / HEAVY / SPECIAL (categorii de gameplay
 * FlowCity, nu valori preluate din TaCZ). Valorile se citesc la folosire (se pot schimba din FAdmin fara restart, Forge
 * reciteste fisierul); durabilitatea se aplica la pornirea jocului.
 */
public final class TacConfig {
    public static final ForgeConfigSpec SPEC;
    public static final String[] NAMES = {"LIGHT", "STANDARD", "HEAVY", "SPECIAL"};
    private static final ForgeConfigSpec.IntValue[] DEF = new ForgeConfigSpec.IntValue[4];
    private static final ForgeConfigSpec.DoubleValue[] TOUGH = new ForgeConfigSpec.DoubleValue[4];
    private static final ForgeConfigSpec.DoubleValue[] KB = new ForgeConfigSpec.DoubleValue[4];
    private static final ForgeConfigSpec.IntValue[] DUR = new ForgeConfigSpec.IntValue[4];
    private static final ForgeConfigSpec.DoubleValue[] BULLET = new ForgeConfigSpec.DoubleValue[4];
    private static final ForgeConfigSpec.BooleanValue WEAR_ON;
    private static final ForgeConfigSpec.DoubleValue WEAR_START;
    private static final ForgeConfigSpec.DoubleValue WEAR_MIN;
    private static final ForgeConfigSpec.DoubleValue WEAR_DIV;
    private static final ForgeConfigSpec.BooleanValue TACZ_ON;
    public static final int[] D_DEF = {2, 4, 6, 5};
    public static final double[] D_TOUGH = {0, 0.5, 2, 1};
    public static final double[] D_KB = {0, 0, 0.1, 0};
    public static final int[] D_DUR = {200, 350, 550, 450};
    public static final double[] D_BULLET = {0.10, 0.25, 0.45, 0.35};

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.comment("Categorii de vesta (gameplay FlowCity). defense: 2 = un pieptar scurt, pieptarul de diamant are 8.",
                "bulletResistance: reducere din damage-ul gloantelor TaCZ (0.25 = -25%), prin atributul tacz:tacz.bullet_resistance.",
                "Durabilitatea se aplica la pornirea jocului; restul se citeste la fiecare lovitura.");
        for (int i = 0; i < 4; i++) {
            b.push(NAMES[i]);
            DEF[i] = b.defineInRange("defense", D_DEF[i], 0, 20);
            TOUGH[i] = b.defineInRange("toughness", D_TOUGH[i], 0.0, 20.0);
            KB[i] = b.defineInRange("knockbackResistance", D_KB[i], 0.0, 1.0);
            DUR[i] = b.defineInRange("durability", D_DUR[i], 1, 5000);
            BULLET[i] = b.defineInRange("bulletResistance", D_BULLET[i], 0.0, 0.9);
            b.pop();
        }
        b.push("WEAR");
        WEAR_ON = b.comment("Uzura: sub startRatio din durabilitate, protectia scade liniar pana la minFactor la 0%.").define("enabled", true);
        WEAR_START = b.defineInRange("startRatio", 0.75, 0.05, 1.0);
        WEAR_MIN = b.defineInRange("minFactor", 0.4, 0.0, 1.0);
        WEAR_DIV = b.comment("Gloantele TaCZ care ignora armura (tacz:bullet_ignore_armor) nu uzeaza vesta in mod vanilla: la fiecare 'bypassDivisor' damage pierde 1 durabilitate.")
                .defineInRange("bypassDivisor", 4.0, 0.5, 100.0);
        b.pop();
        b.push("TACZ");
        TACZ_ON = b.comment("Integrarea cu TaCZ: doar atributul oficial de rezistenta la gloante + uzura. Nu modifica codul TaCZ si nu protejeaza de alte tipuri de damage.")
                .define("enabled", true);
        b.pop();
        SPEC = b.build();
    }

    private TacConfig() {}

    public static int tierIndex(String tier) {
        for (int i = 0; i < 4; i++) if (NAMES[i].equals(tier)) return i;
        return 1;
    }

    public static int defense(int t) {
        try { return DEF[t].get(); } catch (IllegalStateException e) { return D_DEF[t]; }
    }

    public static float toughness(int t) {
        try { return TOUGH[t].get().floatValue(); } catch (IllegalStateException e) { return (float) D_TOUGH[t]; }
    }

    public static float knockback(int t) {
        try { return KB[t].get().floatValue(); } catch (IllegalStateException e) { return (float) D_KB[t]; }
    }

    public static int durability(int t) {
        try { return DUR[t].get(); } catch (IllegalStateException e) { return D_DUR[t]; }
    }

    public static double bulletResistance(int t) {
        try { return BULLET[t].get(); } catch (IllegalStateException e) { return D_BULLET[t]; }
    }

    public static boolean wearOn() {
        try { return WEAR_ON.get(); } catch (IllegalStateException e) { return true; }
    }

    public static double wearStart() {
        try { return WEAR_START.get(); } catch (IllegalStateException e) { return 0.75; }
    }

    public static double wearMin() {
        try { return WEAR_MIN.get(); } catch (IllegalStateException e) { return 0.4; }
    }

    public static double bypassDivisor() {
        try { return WEAR_DIV.get(); } catch (IllegalStateException e) { return 4.0; }
    }

    public static boolean taczOn() {
        try { return TACZ_ON.get(); } catch (IllegalStateException e) { return true; }
    }
}
