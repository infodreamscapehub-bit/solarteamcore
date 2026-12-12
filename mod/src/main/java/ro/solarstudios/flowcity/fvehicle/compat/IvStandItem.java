package ro.solarstudios.flowcity.fvehicle.compat;

import net.minecraft.world.item.ItemStack;

/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public final class IvStandItem {
    private IvStandItem() {}
    public static ItemStack createStack(boolean bag, int ticks) { return ItemStack.EMPTY; }
    public static boolean hasBloodBag(ItemStack s) { return false; }
    public static int getBloodTicks(ItemStack s) { return 0; }
}
