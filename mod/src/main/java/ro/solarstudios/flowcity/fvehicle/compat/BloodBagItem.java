package ro.solarstudios.flowcity.fvehicle.compat;

import net.minecraft.world.item.ItemStack;

/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public final class BloodBagItem {
    private BloodBagItem() {}
    public static int getBloodPercent(int ticks) { return 0; }
    public static int getBloodTicks(ItemStack s) { return 0; }
    public static ItemStack createWithTicks(int t) { return ItemStack.EMPTY; }
}
