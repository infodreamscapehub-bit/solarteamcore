package ro.solarstudios.flowcity.gear;

import net.minecraftforge.common.ForgeConfigSpec;

/** Protectia pe categorii (LIGHT / STANDARD / HEAVY / SPECIAL). Valorile se citesc la folosire; durabilitatea la inregistrare. */
public final class TacConfig {
    public static final ForgeConfigSpec SPEC;
    private static final ForgeConfigSpec.IntValue[] DEF = new ForgeConfigSpec.IntValue[4];
    private static final ForgeConfigSpec.DoubleValue[] TOUGH = new ForgeConfigSpec.DoubleValue[4];
    private static final ForgeConfigSpec.DoubleValue[] KB = new ForgeConfigSpec.DoubleValue[4];
    private static final ForgeConfigSpec.IntValue[] DUR = new ForgeConfigSpec.IntValue[4];
    private static final String[] NAMES = {"LIGHT", "STANDARD", "HEAVY", "SPECIAL"};
    private static final int[] D_DEF = {2, 4, 6, 5};
    private static final double[] D_TOUGH = {0, 0.5, 2, 1};
    private static final double[] D_KB = {0, 0, 0.1, 0};
    private static final int[] D_DUR = {200, 350, 550, 450};

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.comment("Categorii de vesta: acestea sunt categorii de gameplay ale FlowCity (nu valori preluate din TaCZ).",
                "Apararea e in 'semi-armuri' (2 = un pieptar de piele scurt; pieptarul de diamant are 8).",
                "Durabilitatea se aplica la pornirea jocului; restul se citeste la fiecare lovitura.");
        for (int i = 0; i < 4; i++) {
            b.push(NAMES[i]);
            DEF[i] = b.defineInRange("defense", D_DEF[i], 0, 20);
            TOUGH[i] = b.defineInRange("toughness", D_TOUGH[i], 0.0, 20.0);
            KB[i] = b.defineInRange("knockbackResistance", D_KB[i], 0.0, 1.0);
            DUR[i] = b.defineInRange("durability", D_DUR[i], 1, 5000);
            b.pop();
        }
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
}
