package ro.solarstudios.flowcity.fvehicle.compat;

import net.minecraft.world.item.ItemStack;

/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public final class BloodBagItem {
    private BloodBagItem() {}
    public static final int MAX_BLOOD_TICKS = 3600;
    public static int getBloodPercent(int ticks) { return Math.max(0, Math.min(100, Math.round(ticks * 100.0f / MAX_BLOOD_TICKS))); }
    public static int getBloodTicks(ItemStack s) {
        return s == null || s.isEmpty() || !s.hasTag() || !s.getTag().contains("BloodTicksRemaining") ? (s != null && !s.isEmpty() ? MAX_BLOOD_TICKS : 0) : s.getTag().getInt("BloodTicksRemaining");
    }
    public static ItemStack createWithTicks(int t) {
        ItemStack s = new ItemStack(ModItems.PUNGA_SANGE.get());
        if (!s.isEmpty()) s.getOrCreateTag().putInt("BloodTicksRemaining", t);
        return s;
    }
}
