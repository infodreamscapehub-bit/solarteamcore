package ro.solarstudios.flowcity.fvehicle.compat;

import net.minecraft.world.item.ItemStack;

/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public final class ConstructorSafetyManager {
    private ConstructorSafetyManager() {}
    public static boolean isConstructorItem(ItemStack s) { return false; }
}
