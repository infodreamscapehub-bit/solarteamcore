package ro.solarstudios.flowcity.gear;

import net.minecraft.world.item.ItemStack;

/** Starea vestei din durabilitate: factorul de eficienta (protectie) si eticheta de uzura. */
public final class TacWear {
    private TacWear() {}

    /** Raportul durabilitatii ramase, 0..1. */
    public static double ratio(ItemStack s) {
        int max = s.getMaxDamage();
        return max <= 0 ? 1.0 : Math.max(0.0, Math.min(1.0, (max - s.getDamageValue()) / (double) max));
    }

    /** 1.0 pana la startRatio, apoi scade liniar spre minFactor la 0%. */
    public static double factor(ItemStack s) {
        if (!TacConfig.wearOn()) return 1.0;
        double r = ratio(s);
        double start = TacConfig.wearStart();
        if (r >= start) return 1.0;
        double min = TacConfig.wearMin();
        return min + (1.0 - min) * (r / start);
    }

    public static String label(double r) {
        if (r >= 0.9) return "Nouă";
        if (r >= 0.6) return "Bună";
        if (r >= 0.35) return "Uzată";
        if (r >= 0.15) return "Deteriorată";
        return "Critică";
    }

    public static int color(double r) {
        if (r >= 0.6) return 0x55FF55;
        if (r >= 0.35) return 0xFFD24A;
        if (r >= 0.15) return 0xFF9A3C;
        return 0xFF5555;
    }
}
