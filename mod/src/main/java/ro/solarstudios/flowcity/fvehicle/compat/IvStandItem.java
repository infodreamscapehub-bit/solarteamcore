package ro.solarstudios.flowcity.fvehicle.compat;

import net.minecraft.world.item.ItemStack;

/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public final class IvStandItem {
    private IvStandItem() {}
    public static ItemStack createStack(boolean bag, int ticks) {
        ItemStack s = new ItemStack(ModItems.TREPIED_TRANSFUZII.get());
        if (!s.isEmpty()) {
            s.getOrCreateTag().putBoolean("HasBloodBag", bag);
            s.getOrCreateTag().putInt("BloodTicksRemaining", bag ? ticks : 0);
        }
        return s;
    }
    public static boolean hasBloodBag(ItemStack s) { return s != null && !s.isEmpty() && s.hasTag() && s.getTag().getBoolean("HasBloodBag"); }
    public static int getBloodTicks(ItemStack s) { return hasBloodBag(s) ? s.getTag().getInt("BloodTicksRemaining") : 0; }
}
