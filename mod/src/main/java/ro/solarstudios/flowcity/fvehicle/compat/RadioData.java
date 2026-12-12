package ro.solarstudios.flowcity.fvehicle.compat;

import net.minecraft.world.item.ItemStack;

/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public final class RadioData {
    private RadioData() {}
    public static boolean isRadio(ItemStack s) { return false; }
}
